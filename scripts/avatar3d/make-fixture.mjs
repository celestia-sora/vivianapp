// Original low-poly test geometry, not a user avatar or third-party model.
import { mkdirSync, writeFileSync } from "node:fs";
import { fileURLToPath } from "node:url";
const dir = new URL("../../app/src/companionPreview/assets/avatar3d-fixture/", import.meta.url);
mkdirSync(dir, { recursive:true });
const positions = new Float32Array([-.5,-.5,-.5, .5,-.5,-.5, .5,.5,-.5, -.5,.5,-.5, -.5,-.5,.5, .5,-.5,.5, .5,.5,.5, -.5,.5,.5]);
const indices = new Uint16Array([0,2,1,0,3,2,4,5,6,4,6,7,0,4,7,0,7,3,1,2,6,1,6,5,0,1,5,0,5,4,3,7,6,3,6,2]);
const binary = Buffer.concat([Buffer.from(positions.buffer),Buffer.from(indices.buffer)]);
const nodes=[], bones={};
function node(name, xyz, parent = null, extra = {}) {
  const i=nodes.length;
  nodes.push({name, translation:xyz, ...extra});
  if(parent!==null) (nodes[parent].children ??= []).push(i);
  return i;
}
function bone(name, xyz, parent){const index=node(name,xyz,parent);bones[name]={node:index};return index;}
function box(parent,name,xyz,scale,mesh=0){node(name,xyz,parent,{mesh,scale});}
const hips=bone("hips",[0,.80,0],null), spine=bone("spine",[0,.28,0],hips), head=bone("head",[0,.39,0],spine);
box(hips,"Hip armor",[0,0,0],[.37,.22,.25],1);
box(spine,"Torso",[0,.02,0],[.43,.42,.28],0);
box(head,"Head",[0,.064,0],[.43,.38,.33],0);
box(head,"Face display",[0,.064,.174],[.32,.23,.035],2);
box(head,"Eye left",[-.078,.09,.196],[.045,.062,.017],1);
box(head,"Eye right",[.078,.09,.196],[.045,.062,.017],1);
box(head,"Smile",[0,.02,.196],[.085,.021,.017],1);
box(head,"Antenna",[.15,.31,0],[.033,.15,.033],1);
for(const [side,sign] of [["left",1],["right",-1]]){
 const thigh=bone(side+"UpperLeg",[sign*.107,-.03,0],hips);
 const shin=bone(side+"LowerLeg",[0,-.36,0],thigh);
 const foot=bone(side+"Foot",[0,-.36,.033],shin);
 box(thigh,side+" thigh",[0,-.18,0],[.15,.34,.19],0);
 box(shin,side+" shin",[0,-.16,0],[.13,.31,.16],1);
 box(foot,side+" boot",[0,-.015,.046],[.16,.11,.265],0);
 const arm=bone(side+"UpperArm",[sign*.255,.15,0],spine);
 const forearm=bone(side+"LowerArm",[sign*.28,0,0],arm);
 const hand=bone(side+"Hand",[sign*.24,0,0],forearm);
 box(arm,side+" upper arm",[sign*.13,0,0],[.26,.145,.15],1);
 box(forearm,side+" forearm",[sign*.116,0,0],[.23,.133,.135],0);
 box(hand,side+" mitt",[sign*.042,0,0],[.10,.12,.13],1);
}
const json = {
 asset:{version:"2.0",generator:"Vivian original QA geometry"},
 extensionsUsed:["VRMC_vrm"],
 extensions:{VRMC_vrm:{specVersion:"1.0",meta:{name:"Vivian QA robot",authors:["Vivian QA"],licenseUrl:"https://vrm.dev/licenses/1.0/"},humanoid:{humanBones:bones}}},
 scene:0,scenes:[{nodes:[hips]}],nodes,
 meshes:[0,1,2].map(material=>({primitives:[{attributes:{POSITION:0},indices:1,material}]})),
 materials:[[.28,.31,.68,1],[.87,.38,.56,1],[.04,.045,.14,1]].map(baseColorFactor=>({pbrMetallicRoughness:{baseColorFactor,metallicFactor:0,roughnessFactor:.67},doubleSided:true})),
 buffers:[{byteLength:binary.length}],
 bufferViews:[{buffer:0,byteOffset:0,byteLength:positions.byteLength,target:34962},{buffer:0,byteOffset:positions.byteLength,byteLength:indices.byteLength,target:34963}],
 accessors:[{bufferView:0,componentType:5126,count:8,type:"VEC3",min:[-.5,-.5,-.5],max:[.5,.5,.5]},{bufferView:1,componentType:5123,count:indices.length,type:"SCALAR"}],
};
const data=Buffer.from(JSON.stringify(json));
const text=Buffer.concat([data,Buffer.alloc((4-data.length%4)%4,32)]);
const header=Buffer.alloc(12);
header.write("glTF");header.writeUInt32LE(2,4);header.writeUInt32LE(28+text.length+binary.length,8);
function chunk(bytes,id){const h=Buffer.alloc(8);h.writeUInt32LE(bytes.length);h.writeUInt32LE(id,4);return Buffer.concat([h,bytes]);}
writeFileSync(fileURLToPath(new URL("fixture.vrm",dir)),Buffer.concat([header,chunk(text,0x4E4F534A),chunk(binary,0x004E4942)]));
