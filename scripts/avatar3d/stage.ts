import { Avatar3DStage } from "vivian-web-engine/avatar-3d-engine";
import { preloadThreeModules } from "vivian-web-engine/model-runtime-3d";
import { clampModelTransform, DEFAULT_MODEL_TRANSFORM, stepModelZoom, type ModelTransform } from "vivian-web-engine/model-position";

type NativeBridge = { initialized(): void; ready(vertices: number): void; failed(): void; hold(x: number, y: number): void };
type ModelConfig = { url: string; path: string; format: "vrm" | "fbx"; files: string[]; studio?: boolean };
const win = window as Window & { VivianAvatar3D?: NativeBridge; avatarStage?: object };
const canvas = document.querySelector("canvas");
if (!canvas) throw new Error("No avatar canvas");
let stage: Avatar3DStage | null = null;
let abort: AbortController | null = null;
let config: ModelConfig | null = null;
let transform: ModelTransform = { ...DEFAULT_MODEL_TRANSFORM };
let particle = 0;
let mouth = 0;
let paused = false;
let smallMotion = matchMedia("(prefers-reduced-motion: reduce)").matches;
const size = () => ({ width: Math.max(1,canvas.clientWidth), height: Math.max(1,canvas.clientHeight) });
const blocked = new URL("/unavailable-model-resource", location.origin).href;
const allowedRoot = (u: URL) => u.origin === location.origin && (
  u.pathname.startsWith("/avatar-pack/") || u.pathname.startsWith("/avatar-fixture/")
);
function asModelUrl(s: string, base = location.href) {
  try { return new URL(s, base); } catch { return null; }
}
function repaint() {
  const { width, height } = size();
  transform = clampModelTransform(transform, width, height, config?.studio ? "center" : undefined);
  stage?.setTransform(transform);
}
function resize() {
  const { width, height } = size();
  stage?.resize(width, height, Boolean(config?.studio));
  repaint();
}
const listener = new ResizeObserver(resize);
listener.observe(canvas);
function persist() {
  if (config) {
    try { localStorage.setItem("native-avatar-pos:" + config.url, JSON.stringify(transform)); } catch {}
  }
}
function zoom(direction: -1 | 1) {
  const { width,height } = size();
  const finish = stepModelZoom(transform,direction,width,height,config?.studio ? "center" : undefined);
  animateTransform(finish);
}
function animateTransform(to: ModelTransform) {
  if (particle) cancelAnimationFrame(particle);
  const from = transform;
  if (smallMotion) { transform = to; repaint(); persist(); return; }
  const now = performance.now();
  const tick = (t: number) => {
    const p = Math.min(1,(t-now)/215);
    const eased = 1 - (1-p)**3;
    transform = {x:from.x+(to.x-from.x)*eased,y:from.y+(to.y-from.y)*eased,scale:from.scale+(to.scale-from.scale)*eased};
    repaint();
    if (p < 1) particle=requestAnimationFrame(tick);
    else { particle=0; persist(); }
  };
  particle=requestAnimationFrame(tick);
}
async function load(next: ModelConfig) {
  abort?.abort();
  stage?.dispose();
  stage = null;
  config=next;
  const url=asModelUrl(next.url);
  if (!url || !allowedRoot(url)) { win.VivianAvatar3D?.failed(); return; }
  const ctrl=new AbortController();
  abort=ctrl;
  transform={...DEFAULT_MODEL_TRANSFORM};
  try {
    const saved=JSON.parse(localStorage.getItem("native-avatar-pos:"+next.url) ?? "{}");
    if ([saved.x,saved.y,saved.scale].every(Number.isFinite)) transform=saved;
  } catch {}
  try {
    const modules=await preloadThreeModules();
    if (ctrl.signal.aborted) return;
    const scope=url.pathname.split("/").slice(0,next.url.includes("/avatar-pack/")?3:2).join("/")+"/";
    const packBase = new URL(scope,location.origin);
    const assetMap = new Map<string,string>();
    for (const file of next.files) {
      const encoded = file.split("/").map(encodeURIComponent).join("/");
      const asset = new URL(encoded,packBase);
      if (!asset.pathname.startsWith(scope)) continue;
      const basename=file.split("/").at(-1)?.toLowerCase();
      if (basename && !assetMap.has(basename)) assetMap.set(basename,asset.href);
    }
    const safeResolve=(raw: string) => {
      if (/^(?:blob:|data:image\/)/i.test(raw)) return raw;
      const resolved=asModelUrl(raw,url.href);
      if (!resolved || resolved.origin!==location.origin || !resolved.pathname.startsWith(scope)) return blocked;
      const basename=decodeURIComponent(resolved.pathname.split("/").at(-1) ?? "").toLowerCase();
      return assetMap.get(basename) ?? resolved.href;
    };
    const instance=new Avatar3DStage(canvas,modules,{quality:"auto",lightingMode:"anime"});
    stage=instance;
    resize();
    const info=await instance.loadModel({
      format:next.format,
      entryPath:next.path,
      entryUrl:url.href,
      companionMotionUrls:[],
      resolveAssetUrl:safeResolve,
      findTextureForMaterial:(material: string)=>{
        const normalized = material.toLowerCase();
        return [...assetMap].find(([n]) => /\.(png|jpe?g|webp)$/i.test(n) &&
          !/(normal|rough|metal|shadow|preview|thumbnail)/.test(n) && n.split(".")[0] === normalized)?.[1] ?? null;
      },
      dispose(){},
    },ctrl.signal);
    if (ctrl.signal.aborted) return;
    instance.setMouthOpen(mouth);
    instance.setExternalPaused(paused);
    resize();
    win.VivianAvatar3D?.ready(info.vertexCount ?? 0);
  } catch {
    if (!ctrl.signal.aborted) {
      stage?.dispose(); stage=null; win.VivianAvatar3D?.failed();
    }
  }
}

type Contact={x:number;y:number};
const contacts=new Map<number,Contact>();
let previousTap=0;
let start: Contact | null=null;
let sentHold=false;
let timer=0;
let moved=false;
function stopHold(){ if(timer) clearTimeout(timer);timer=0; }
const distance=()=>{ const [a,b]=contacts.values();return a&&b?Math.hypot(a.x-b.x,a.y-b.y):0; };
canvas.addEventListener("pointerdown", (e)=>{
  if(e.button!==0 || !stage?.hasAvatar()) return;
  if(particle) { cancelAnimationFrame(particle);particle=0; }
  contacts.set(e.pointerId,{x:e.clientX,y:e.clientY});
  canvas.setPointerCapture(e.pointerId);
  stopHold();
  if(contacts.size===1) {
    start={x:e.clientX,y:e.clientY}; sentHold=false; moved=false;
    timer=window.setTimeout(()=> {
      if(!start || moved || contacts.size!==1) return;
      sentHold=true;
      win.VivianAvatar3D?.hold(Math.round(start.x),Math.round(start.y));
    },450);
  } else { moved=true; }
});
canvas.addEventListener("pointermove",(e)=>{
  const previous=contacts.get(e.pointerId);
  if(!previous || sentHold) return;
  const prior=distance();
  const now={x:e.clientX,y:e.clientY};
  contacts.set(e.pointerId,now);
  if(start && Math.hypot(now.x-start.x,now.y-start.y)>9) { moved=true; stopHold(); }
  if(contacts.size>1) {
    const next=distance();
    if(prior>0) transform={...transform,scale:transform.scale*(next/prior)};
    repaint();
  } else if(moved) {
    transform={...transform,x:transform.x+now.x-previous.x,y:transform.y+now.y-previous.y};
    repaint();
  }
});
function release(e:PointerEvent){
  if(!contacts.delete(e.pointerId)) return;
  stopHold();
  if(contacts.size) return;
  if(e.type==="pointerup"&&!moved&&!sentHold) {
    const time=performance.now();
    if(previousTap>0 && time-previousTap<290) { animateTransform({...DEFAULT_MODEL_TRANSFORM}); previousTap=0; }
    else previousTap=time;
  } else previousTap=0;
  start=null;
  if(moved) persist();
}
canvas.addEventListener("pointerup",release);
canvas.addEventListener("pointercancel",release);
canvas.addEventListener("wheel",e=>{ if(!stage?.hasAvatar()) return;e.preventDefault();zoom(e.deltaY<0?1:-1);},{passive:false});
canvas.addEventListener("contextmenu",e=>{ e.preventDefault();if(stage?.hasAvatar()&&!sentHold) win.VivianAvatar3D?.hold(e.clientX,e.clientY); });
canvas.addEventListener("webglcontextlost",e=>{e.preventDefault();win.VivianAvatar3D?.failed();});
win.avatarStage={
  load, zoom, reset:()=>animateTransform({...DEFAULT_MODEL_TRANSFORM}),
  mouth:(level:number)=>{ mouth=level;stage?.setMouthOpen(level); },
  expressions:(names:string[])=>stage?.setSavedExpressions(names),
  motion:(value:boolean)=>{smallMotion=!value;},
  pause:(value:boolean)=>{paused=value;stage?.setExternalPaused(value);},
  dispose:()=>{abort?.abort();stopHold();listener.disconnect();if(particle)cancelAnimationFrame(particle);stage?.dispose();stage=null;},
};
win.VivianAvatar3D?.initialized();
