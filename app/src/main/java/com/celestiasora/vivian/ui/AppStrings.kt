package com.celestiasora.vivian.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf

enum class UiLang(val nativeName: String) {
    EN("English"),
    TH("ไทย"),
    JA("日本語"),
    KO("한국어"),
    ZH("中文"),
}

fun uiLangFor(language: String): UiLang = when (language) {
    "th" -> UiLang.TH
    "en" -> UiLang.EN
    "ja" -> UiLang.JA
    "ko" -> UiLang.KO
    "zh" -> UiLang.ZH
    else -> UiLang.EN // "global" uses english ui
}

val LocalUiLang = staticCompositionLocalOf { UiLang.EN }

@Composable
fun tr(key: String): String = stringFor(LocalUiLang.current, key)

@Composable
fun trFormat(key: String, vararg args: Any): String =
    stringFor(LocalUiLang.current, key).format(*args)

fun stringFor(lang: UiLang, key: String): String =
    STRINGS[key]?.get(lang) ?: STRINGS[key]?.get(UiLang.EN) ?: key

fun formatFor(lang: UiLang, key: String, vararg args: Any): String =
    stringFor(lang, key).format(*args)

fun dataString(language: String, key: String): String = stringFor(uiLangFor(language), key)

private fun entry(en: String, th: String, ja: String, ko: String, zh: String) = mapOf(
    UiLang.EN to en,
    UiLang.TH to th,
    UiLang.JA to ja,
    UiLang.KO to ko,
    UiLang.ZH to zh,
)

private val STRINGS: Map<String, Map<UiLang, String>> = mapOf(
    "cancel" to entry("Cancel", "ยกเลิก", "キャンセル", "취소", "取消"),
    "save" to entry("Save", "บันทึก", "保存", "저장", "保存"),
    "delete" to entry("Delete", "ลบ", "削除", "삭제", "删除"),
    "edit" to entry("Edit", "แก้ไข", "編集", "편집", "编辑"),
    "close" to entry("Close", "ปิด", "閉じる", "닫기", "关闭"),
    "back" to entry("Back", "ย้อนกลับ", "戻る", "뒤로", "返回"),

    "title.menu" to entry("Menu", "เมนู", "メニュー", "메뉴", "菜单"),
    "title.conversations" to entry("Conversations", "บทสนทนา", "会話", "대화", "对话"),
    "title.memories" to entry("Memories", "ความทรงจำ", "記憶", "기억", "记忆"),
    "title.character" to entry("Character", "ตัวละคร", "キャラクター", "캐릭터", "角色"),
    "title.scenes" to entry("Scenes", "ฉาก", "シーン", "장면", "场景"),
    "title.voice" to entry("Voice", "เสียง", "音声", "음성", "语音"),
    "title.status" to entry("Status", "สถานะ", "ステータス", "상태", "状态"),
    "title.settings" to entry("Settings", "การตั้งค่า", "設定", "설정", "设置"),

    "voice.vivianVoice" to entry(
        "Vivian's voice", "เสียงของ Vivian", "Vivian の声", "Vivian의 목소리", "Vivian 的声音",
    ),
    "voice.readAloud" to entry(
        "Read messages aloud", "อ่านข้อความออกเสียง", "メッセージを読み上げる", "메시지 소리내어 읽기", "朗读消息",
    ),
    "voice.readAloudHint" to entry(
        "Turn it off if you prefer quiet chats",
        "ปิดไว้ได้ถ้าอยากคุยเงียบ ๆ",
        "静かに過ごしたいときはオフにできます",
        "조용히 대화하고 싶으면 끌 수 있어요",
        "想安静聊天时可以关闭",
    ),
    "voice.langSection" to entry(
        "App & speech language", "ภาษาของแอปและการพูด", "アプリと音声の言語", "앱 및 음성 언어", "应用与语音语言",
    ),
    "voice.langHint" to entry(
        "Changes the whole app interface, Vivian's replies and her reading voice",
        "เปลี่ยนอินเทอร์เฟซทั้งแอป คำตอบ และเสียงอ่านของ Vivian",
        "アプリ全体の表示言語・返答・読み上げを変更します",
        "앱 전체 인터페이스, 답변, 음성 읽기를 변경합니다",
        "更改整个应用界面、Vivian 的回复和朗读语音",
    ),

    // status
    "status.account" to entry("Account", "บัญชี", "アカウント", "계정", "账户"),
    "status.user" to entry("User", "ผู้ใช้", "ユーザー", "사용자", "用户"),
    "status.tokenSession" to entry(
        "Pasted-token session", "เซสชันที่วางโทเคน", "貼り付けトークンのセッション", "토큰 붙여넣기 세션", "粘贴令牌的会话",
    ),
    "status.server" to entry("Server", "เซิร์ฟเวอร์", "サーバー", "서버", "服务器"),
    "status.syncedData" to entry(
        "Data synced with cloud", "ข้อมูลที่ซิงก์กับคลาวด์", "クラウドと同期したデータ", "클라우드와 동기화된 데이터", "与云端同步的数据",
    ),
    "status.countOnPage" to entry(
        "%d on this page", "%d รายการในหน้านี้", "%d 件（このページ）", "이 페이지에 %d개", "本页 %d 条",
    ),
    "status.memoryCount" to entry("%d memories", "%d ความจำ", "記憶 %d 件", "기억 %d개", "%d 条记忆"),
    "status.sceneCount" to entry("%d scenes", "%d ฉาก", "シーン %d 件", "장면 %d개", "%d 个场景"),
    "status.activeScene" to entry(
        "Active scene", "ฉากที่ใช้งานอยู่", "使用中のシーン", "사용 중인 장면", "使用中的场景",
    ),
    "status.sceneOff" to entry("Scene off", "ปิดฉากอยู่", "シーン オフ", "장면 꺼짐", "场景已关闭"),
    "status.live2d" to entry("Live2D model", "โมเดล Live2D", "Live2D モデル", "Live2D 모델", "Live2D 模型"),
    "status.activeModel" to entry(
        "Active model", "โมเดลที่ใช้งานอยู่", "使用中のモデル", "사용 중인 모델", "使用中的模型",
    ),
    "status.noModel" to entry("Not selected", "ยังไม่ได้เลือก", "未選択", "선택 안 됨", "未选择"),
    "status.cloudPacks" to entry(
        "Packs in cloud", "แพ็กในคลาวด์", "クラウドのパック", "클라우드 팩", "云端包",
    ),
    "status.devicePacks" to entry(
        "Packs on this device", "แพ็กบนเครื่องนี้", "この端末のパック", "이 기기의 팩", "本设备上的包",
    ),
    "status.noData" to entry("No data", "ไม่มีข้อมูล", "データなし", "데이터 없음", "无数据"),
    "status.packCount" to entry(
        "%d packs · %s", "%d แพ็ก · %s", "%d パック · %s", "팩 %d개 · %s", "%d 个包 · %s",
    ),
    "status.noneYet" to entry("None yet", "ยังไม่มี", "まだありません", "아직 없음", "暂无"),
    "status.connections" to entry(
        "Cloud connections", "การเชื่อมต่อคลาวด์", "クラウド接続", "클라우드 연결", "云端连接",
    ),
    "status.vercel" to entry(
        "Vercel API · bearer token", "Vercel API · bearer token", "Vercel API · bearer token",
        "Vercel API · bearer token", "Vercel API · bearer token",
    ),
    "status.supabase" to entry(
        "Supabase · chat history", "Supabase · ประวัติแชท", "Supabase · 会話履歴", "Supabase · 대화 기록", "Supabase · 聊天记录",
    ),
    "status.cloudflare" to entry(
        "Cloudflare · auth", "Cloudflare · ระบบยืนยัน", "Cloudflare · 認証", "Cloudflare · 인증", "Cloudflare · 认证",
    ),
    "status.connected" to entry("Connected", "เชื่อมต่อแล้ว", "接続済み", "연결됨", "已连接"),
    "status.offline" to entry("Offline", "ออฟไลน์", "オフライン", "오프라인", "离线"),
    "status.checking" to entry("Checking…", "กำลังตรวจสอบ…", "確認中…", "확인 중…", "检查中…"),
    "status.tokenOk" to entry(
        "Bearer token connected", "Bearer token เชื่อมต่อเรียบร้อย", "Bearer トークン接続済み",
        "Bearer 토큰 연결됨", "Bearer 令牌已连接",
    ),
    "status.http" to entry("HTTP %d", "HTTP %d", "HTTP %d", "HTTP %d", "HTTP %d"),
    "status.note" to entry(
        "This data lives on your device and syncs to every platform under the same account",
        "ข้อมูลนี้อยู่บนอุปกรณ์และซิงก์กับบัญชีเดียวกันทุกแพลตฟอร์ม",
        "このデータは端末内にあり、同じアカウントですべてのプラットフォームと同期します",
        "이 데이터는 기기에 있으며 같은 계정으로 모든 플랫폼과 동기화됩니다",
        "此数据保存在设备上，并通过同一账号在所有平台同步",
    ),

    // memory
    "memory.remembered" to entry(
        "What Vivian remembers", "สิ่งที่ Vivian จดจำ", "Vivian が覚えていること", "Vivian이 기억하는 것", "Vivian 记得的事",
    ),
    "memory.reload" to entry("Reload", "โหลดใหม่", "再読み込み", "새로고침", "重新加载"),
    "memory.add" to entry(
        "Add a memory", "เพิ่มความทรงจำ", "記憶を追加", "기억 추가", "添加记忆",
    ),
    "memory.empty" to entry(
        "Vivian hasn't noticed anything yet",
        "ยังไม่มีอะไรที่ Vivian สังเกตเห็นเลย",
        "Vivian はまだ何も気づいていません",
        "아직 Vivian이 알아차린 게 없어요",
        "Vivian 还没有注意到什么",
    ),
    "memory.editTitle" to entry(
        "Edit a memory", "แก้ไขความทรงจำ", "記憶を編集", "기억 편집", "编辑记忆",
    ),
    "memory.placeholder" to entry(
        "e.g. likes less-sweet iced tea",
        "เช่น ชอบชาเย็นหวานน้อย",
        "例：アイスティーは甘さ控えめが好き",
        "예: 아이스티는 덜 달게 좋아해",
        "例如：喜欢少糖的冰茶",
    ),
    "memory.category" to entry("Category", "หมวดหมู่", "カテゴリー", "카테고리", "分类"),
    "memory.importance" to entry("Importance", "ความสำคัญ", "重要度", "중요도", "重要程度"),
    "memory.editSummary" to entry(
        "Edit summary", "แก้ไขสรุป", "要約を編集", "요약 편집", "编辑摘要",
    ),
    "memory.makeSummary" to entry(
        "Create summary", "สร้างสรุป", "要約を作成", "요약 생성", "创建摘要",
    ),
    "memory.remakeSummary" to entry(
        "New summary", "สรุปใหม่", "要約を更新", "요약 다시 만들기", "重新生成摘要",
    ),
    "memory.generating" to entry(
        "Summarizing memories with GPT-OSS-20B…",
        "กำลังสรุปความจำด้วย GPT-OSS-20B…",
        "GPT-OSS-20B で記憶を要約しています…",
        "GPT-OSS-20B로 기억을 요약하는 중…",
        "正在使用 GPT-OSS-20B 总结记忆…",
    ),
    "memory.noSummary" to entry(
        "No overall summary yet — tap refresh above to create one",
        "ยังไม่มีสรุปภาพรวมความจำ แตะปุ่มรีเฟรชด้านบนเพื่อสร้างสรุป",
        "まだ全体の要約がありません。上の更新ボタンで作成できます",
        "아직 전체 요약이 없어요. 위의 새로고침 버튼을 눌러 만들어 보세요",
        "还没有整体摘要 — 点上方的刷新按钮来创建",
    ),
    "memory.summaryPh" to entry(
        "An overall summary of what Vivian remembers about you…",
        "สรุปภาพรวมสิ่งที่ Vivian จดจำเกี่ยวกับคุณ…",
        "Vivian があなたについて覚えていることの要約…",
        "Vivian이 당신에 대해 기억하는 것의 요약…",
        "Vivian 记得关于你的事的总体摘要…",
    ),
    "memory.editSummaryTitle" to entry(
        "Edit memory summary", "แก้ไขสรุปความจำ", "記憶の要約を編集", "기억 요약 편집", "编辑记忆摘要",
    ),

    // character
    "char.tabModels" to entry("Models", "โมเดล", "モデル", "모델", "模型"),
    "char.tabExpression" to entry("Expression", "อารมณ์", "表情", "표정", "表情"),
    "char.tabPose" to entry("Pose", "ท่าทาง", "ポーズ", "포즈", "动作"),
    "char.noPacks" to entry(
        "No model packs in the cloud yet",
        "ยังไม่มีแพ็กโมเดลในคลาวด์",
        "クラウドにモデルパックがまだありません",
        "클라우드에 모델 팩이 아직 없어요",
        "云端还没有模型包",
    ),
    "char.loadModel" to entry(
        "Load model", "โหลดโมเดล", "モデルを読み込む", "모델 로드", "加载模型",
    ),
    "char.loadingModel" to entry(
        "Loading model…", "กำลังโหลดโมเดล…", "モデルを読み込み中…", "모델 로드 중…", "正在加载模型…",
    ),
    "char.loaded" to entry(
        "Loaded", "โหลดเสร็จแล้ว", "読み込み済み", "로드 완료", "加载完成",
    ),
    "char.unloadModel" to entry(
        "Unload model", "ถอดโมเดลออก", "モデルを切り離す", "모델 언로드", "卸载模型",
    ),
    "char.textureQuality" to entry(
        "Texture quality", "คุณภาพเท็กซ์เจอร์", "テクスチャ品質", "텍스처 품질", "贴图质量",
    ),
    "char.reloadModel" to entry(
        "Reload model", "โหลดโมเดลใหม่", "モデルを再読み込み", "모델 다시 로드", "重新加载模型",
    ),
    "char.resetPosition" to entry(
        "Reset position & zoom", "รีเซ็ตตำแหน่งและซูม", "位置とズームをリセット", "위치 및 줌 초기화", "重置位置和缩放",
    ),
    "char.importTitle" to entry(
        "Pick a .zip file to upload a model",
        "เลือกไฟล์ .zip เพื่ออัปโหลดโมเดล",
        ".zip ファイルを選んでモデルをアップロード",
        ".zip 파일을 선택해 모델 업로드",
        "选择 .zip 文件上传模型",
    ),
    "char.uploading" to entry(
        "Uploading to cloud… %d%%",
        "อัปโหลดขึ้นคลาวด์… %d%%",
        "クラウドにアップロード中… %d%%",
        "클라우드에 업로드 중… %d%%",
        "正在上传到云端… %d%%",
    ),
    "char.uploadNote" to entry(
        "Packs are split into 16 MB parts for upload",
        "แพ็กจะถูกแบ่งเป็นชิ้น ๆ ส่งขึ้นคลาวด์ทีละ 16 MB",
        "パックは 16 MB 単位に分割してアップロードされます",
        "팩은 16 MB 단위로 나뉘어 업로드됩니다",
        "包会分成 16 MB 的分片上传",
    ),
    "char.importDesc" to entry(
        "New imports are saved privately to cloud and cached on this device. Include the .model3.json, .moc3, textures and animation files.",
        "การอัปโหลดใหม่จะถูกเก็บส่วนตัวบนคลาวด์และแคชไว้บนเครื่องนี้ ต้องมีไฟล์ .model3.json, .moc3, เท็กซ์เจอร์ และไฟล์แอนิเมชัน",
        "新しいインポートはクラウドに非公開で保存され、この端末にキャッシュされます。.model3.json・.moc3・テクスチャ・アニメーションファイルを含めてください。",
        "새 가져오기는 클라우드에 비공개로 저장되고 이 기기에 캐시됩니다. .model3.json, .moc3, 텍스처, 애니메이션 파일을 포함하세요.",
        "新导入的内容会私密保存到云端并缓存在本设备。请包含 .model3.json、.moc3、贴图和动画文件。",
    ),
    "char.usage" to entry(
        "Models + scenes: %s", "โมเดล + ฉาก: %s", "モデル + シーン: %s", "모델 + 장면: %s", "模型 + 场景：%s",
    ),
    "char.deletePkg" to entry(
        "Delete this package from cloud and this device",
        "ลบแพ็กโมเดลนี้จากคลาวด์และเครื่องนี้",
        "このパッケージをクラウドと端末から削除",
        "이 패키지를 클라우드와 기기에서 삭제",
        "从云端和本设备删除此包",
    ),
    "char.deleteTitle" to entry(
        "Delete this model pack?", "ลบแพ็กโมเดล?", "このモデルパックを削除しますか？", "이 모델 팩을 삭제할까요?", "删除此模型包？",
    ),
    "char.deleteBody" to entry(
        "\"%s\" will be deleted from the cloud and this device immediately. If it is in use, Vivian returns to an empty model.",
        "\"%s\" จะถูกลบจากคลาวด์และจากเครื่องนี้ทันที ถ้ากำลังใช้อยู่ Vivian จะกลับไปเป็นโมเดลว่าง",
        "\"%s\" はクラウドとこの端末からすぐに削除されます。使用中の場合は Vivian が空のモデルに戻ります。",
        "\"%s\"은(는) 클라우드와 이 기기에서 즉시 삭제됩니다. 사용 중이라면 Vivian은 빈 모델로 돌아갑니다.",
        "“%s” 将立即从云端和本设备删除。如果正在使用，Vivian 会回到空模型。",
    ),
    "char.statusLoaded" to entry(
        "Live2D loaded — %d expressions · %d motions",
        "โหลด Live2D แล้ว — %d อารมณ์ · %d มูฟเมนต์",
        "Live2D 読み込み済み — 表情 %d · モーション %d",
        "Live2D 로드됨 — 표정 %d · 모션 %d",
        "Live2D 已加载 — %d 个表情 · %d 个动作",
    ),
    "char.statusOnDevice" to entry(
        "On this device — not loaded yet",
        "อยู่บนเครื่องนี้ — ยังไม่ได้โหลด",
        "この端末にあります — まだ読み込まれていません",
        "이 기기에 있음 — 아직 로드 안 됨",
        "已在本设备 — 尚未加载",
    ),
    "char.statusNotDevice" to entry(
        "Not on this device yet — tap the card to download",
        "ยังไม่อยู่บนเครื่องนี้ — แตะการ์ดเพื่อดาวน์โหลด",
        "まだこの端末にありません — カードをタップしてダウンロード",
        "아직 이 기기에 없어요 — 카드를 탭해 다운로드",
        "尚未下载到本设备 — 点按卡片下载",
    ),
    "char.badgeLoaded" to entry("Loaded", "โหลดแล้ว", "読込済み", "로드됨", "已加载"),
    "char.prev" to entry("Prev", "ก่อนหน้า", "前へ", "이전", "上一个"),
    "char.next" to entry("Next", "ถัดไป", "次へ", "다음", "下一个"),
    "char.deleteDeviceBtn" to entry(
        "Delete from this device", "ลบในเครื่องนี้", "この端末から削除", "이 기기에서 삭제", "从本设备删除",
    ),
    "char.deleteDeviceTitle" to entry(
        "Remove the on-device copy?", "ลบสำเนาในเครื่องนี้?", "端末内のコピーを削除しますか？",
        "기기 내 사본을 삭제할까요?", "删除本设备上的副本？",
    ),
    "char.deleteDeviceBody" to entry(
        "\"%s\" files are removed from this device. The pack stays in the cloud, so you can download it again.",
        "\"%s\" จะถูกลบออกจากเครื่องนี้ โมเดลยังอยู่บนคลาวด์และดาวน์โหลดกลับมาได้",
        "「%s」のファイルをこの端末から削除します。クラウドには残るため、再ダウンロードできます",
        "\"%s\" 파일을 이 기기에서 삭제해요. 클라우드에는 남아 있어서 다시 다운로드할 수 있어요",
        "将从本设备删除“%s”的文件。云端仍保留，可重新下载",
    ),
    "char.deleteCloudBtn" to entry(
        "Delete from cloud", "ลบจากคลาวด์", "クラウドから削除", "클라우드에서 삭제", "从云端删除",
    ),
    "char.deleteCloudTitle" to entry(
        "Delete the cloud pack?", "ลบแพ็กบนคลาวด์?", "クラウドのパックを削除しますか？",
        "클라우드 팩을 삭제할까요?", "删除云端包？",
    ),
    "char.deleteCloudBody" to entry(
        "\"%s\" will be removed from your cloud account. Files already on this device are kept.",
        "\"%s\" จะถูกลบออกจากบัญชีคลาวด์ ไฟล์ที่อยู่ในเครื่องนี้จะยังอยู่",
        "「%s」をクラウドアカウントから削除します。端末内のファイルは残ります",
        "\"%s\" 을(를) 클라우드 계정에서 삭제해요. 이 기기에 있는 파일은 유지돼요",
        "将从云端账户删除“%s”。本设备上已有的文件会保留",
    ),
    "char.badgeOnDevice" to entry("On device", "บนเครื่อง", "端末内", "기기 내", "已下载"),
    "char.badgeCloud" to entry("Cloud", "คลาวด์", "クラウド", "클라우드", "云端"),
    "char.onThisDevice" to entry("On this device", "บนเครื่องนี้", "この端末", "이 기기에 있음", "在本设备"),
    "char.cloudModel" to entry("Cloud model", "โมเดลคลาวด์", "クラウドモデル", "클라우드 모델", "云端模型"),
    "char.expressionsEmpty" to entry(
        "No active model — pick one in the Models tab first",
        "ยังไม่มีโมเดลที่ใช้งานอยู่ — ไปที่แท็บ Models เพื่อเลือกโมเดลก่อนนะ",
        "使用中のモデルがありません — 先にモデルタブで選んでください",
        "사용 중인 모델이 없어요 — 먼저 모델 탭에서 선택하세요",
        "没有使用中的模型 — 请先在模型标签页选择",
    ),
    "char.expressionsHint" to entry(
        "Pick the expressions Vivian keeps when the model loads (%d)",
        "เลือกอารมณ์ที่จะให้ Vivian อยู่ตอนโมเดลโหลด (%d อารมณ์)",
        "モデル読み込み時に Vivian が保つ表情を選びます（%d）",
        "모델이 로드될 때 Vivian이 유지할 표정을 선택하세요 (%d)",
        "选择模型加载时 Vivian 保持的表情（%d）",
    ),
    "char.expressionsNote" to entry(
        "Vivian will call the chosen expressions every time this model loads",
        "Vivian จะเรียกอารมณ์ที่เลือกไว้ทุกครั้งที่โมเดลนี้โหลด",
        "Vivian はこのモデルを読み込むたびに選択した表情を呼び出します",
        "Vivian은 이 모델이 로드될 때마다 선택한 표정을 불러옵니다",
        "每次加载此模型时，Vivian 都会调用所选表情",
    ),
    "char.poseCount" to entry(
        "This model has %d motion groups", "โมเดลนี้มี %d กลุ่มมูฟเมนต์",
        "このモデルにはモーショングループが %d 個あります", "이 모델에는 모션 그룹이 %d개 있어요", "此模型有 %d 个动作组",
    ),
    "char.poseEmpty" to entry(
        "This model has no motion files (.motion3.json) yet",
        "โมเดลนี้ยังไม่มีไฟล์มูฟเมนต์ (.motion3.json)",
        "このモデルにはまだモーションファイル（.motion3.json）がありません",
        "이 모델에는 아직 모션 파일(.motion3.json)이 없어요",
        "此模型还没有动作文件（.motion3.json）",
    ),

    // settings
    "set.loggedIn" to entry("Signed in", "เข้าสู่ระบบอยู่", "ログイン中", "로그인 중", "已登录"),
    "set.signOut" to entry("Sign out", "ออก", "ログアウト", "로그아웃", "退出"),
    "set.instructions" to entry(
        "Custom instructions", "คำสั่งเฉพาะตัว", "カスタム指示", "사용자 지정 지시", "自定义指令",
    ),
    "set.instructionsHint" to entry(
        "Tell Vivian how she should talk to you — saved to your account and synced to every device",
        "บอก Vivian ว่าควรพูดคุยกับคุณแบบไหน — บันทึกไว้ในบัญชีและซิงก์ทุกอุปกรณ์",
        "Vivian に話し方を指示できます — アカウントに保存され、すべての端末と同期されます",
        "Vivian에게 대화 방식을 지시하세요 — 계정에 저장되고 모든 기기와 동기화됩니다",
        "告诉 Vivian 该如何和你说话 — 保存到账号并同步到所有设备",
    ),
    "set.instructionsPh" to entry(
        "e.g. call me Hutao, be direct, not too sweet",
        "เช่น เรียกฉันว่าฮัทโอะ พูดตรง ๆ ไม่ต้องหวานมาก",
        "例：フータオと呼んで、率直に、甘すぎず",
        "예: 후타오라고 불러줘, 솔직하게, 너무 달지 않게",
        "例如：叫我 Hutao，说话直接，不用太甜",
    ),
    "set.server" to entry("Server", "เซิร์ฟเวอร์", "サーバー", "서버", "服务器"),
    "set.useAddress" to entry(
        "Use this address", "ใช้ที่อยู่นี้", "このアドレスを使う", "이 주소 사용", "使用此地址",
    ),
    "set.serverDefault" to entry(
        "Default: vivianlabs.vercel.app", "ค่าเริ่มต้น: vivianlabs.vercel.app",
        "既定: vivianlabs.vercel.app", "기본값: vivianlabs.vercel.app", "默认：vivianlabs.vercel.app",
    ),
    "set.serverHttpNote" to entry(
        "http works only for localhost / 10.0.2.2 during testing",
        "ใช้ http ได้เฉพาะ localhost / 10.0.2.2 สำหรับทดสอบ",
        "http はテスト用の localhost / 10.0.2.2 のみ有効です",
        "http는 테스트용 localhost / 10.0.2.2에서만 가능합니다",
        "测试时仅 localhost / 10.0.2.2 可用 http",
    ),
    "set.resetSection" to entry(
        "Reset Vivian", "รีเซ็ต Vivian", "Vivian をリセット", "Vivian 초기화", "重置 Vivian",
    ),
    "set.resetDesc" to entry(
        "Delete all memories, conversations and scenes, then start fresh with Vivian. This cannot be undone.",
        "ลบความทรงจำ บทสนทนา และฉากทั้งหมด แล้วเริ่มต้นใหม่กับ Vivian การกระทำนี้ย้อนกลับไม่ได้",
        "すべての記憶・会話・シーンを削除し、Vivian を最初からやり直します。この操作は元に戻せません。",
        "모든 기억, 대화, 장면을 삭제하고 Vivian을 처음부터 다시 시작합니다. 되돌릴 수 없어요.",
        "删除所有记忆、对话和场景，然后与 Vivian 重新开始。此操作无法撤销。",
    ),
    "set.resetBtn" to entry(
        "Reset memories", "รีเซ็ตความทรงจำ", "記憶をリセット", "기억 초기화", "重置记忆",
    ),
    "set.resetTitle" to entry(
        "Reset Vivian?", "รีเซ็ต Vivian?", "Vivian をリセットしますか？", "Vivian을 초기화할까요?", "重置 Vivian？",
    ),
    "set.resetBody" to entry(
        "Memories, cloud conversations and scenes will be gone forever. This cannot be undone.",
        "ความทรงจำ บทสนทนาบนคลาวด์ และฉากจะหายถาวร การกระทำนี้ย้อนกลับไม่ได้",
        "記憶・クラウドの会話・シーンは永久に消えます。元に戻せません。",
        "기억, 클라우드 대화, 장면이 영구히 사라집니다. 되돌릴 수 없어요.",
        "记忆、云端对话和场景将永久消失。无法撤销。",
    ),
    "set.resetConfirm" to entry("Reset", "รีเซ็ต", "リセット", "초기화", "重置"),
    "set.signOutTitle" to entry(
        "Sign out?", "ออกจากระบบ?", "ログアウトしますか？", "로그아웃할까요?", "退出登录？",
    ),
    "set.signOutBody" to entry(
        "Local chat history will be deleted, but cloud memories remain.",
        "ประวัติแชทในเครื่องจะถูกลบ แต่ความทรงจำบนคลาวด์ยังอยู่",
        "端末のチャット履歴は削除されますが、クラウドの記憶は残ります。",
        "기기의 채팅 기록은 삭제되지만 클라우드 기억은 남아요.",
        "本机聊天记录将被删除，但云端记忆会保留。",
    ),
    "set.signOutConfirm" to entry(
        "Sign out", "ออกจากระบบ", "ログアウト", "로그아웃", "退出",
    ),
    "set.footer" to entry(
        "Memories sync with web and desktop", "ข้อมูลความทรงจำซิงก์กับเว็บและเดสก์ท็อป",
        "記憶はウェブ版とデスクトップ版と同期します", "기억은 웹과 데스크톱과 동기화됩니다", "记忆与网页版和桌面版同步",
    ),
    "set.updates" to entry(
        "App updates", "อัปเดตแอป", "アプリのアップデート", "앱 업데이트", "应用更新",
    ),
    "set.versionLabel" to entry(
        "Current version: %s", "เวอร์ชันปัจจุบัน: %s", "現在のバージョン: %s", "현재 버전: %s", "当前版本：%s",
    ),
    "set.checkUpdates" to entry(
        "Check for updates", "ตรวจหาอัปเดต", "アップデートを確認", "업데이트 확인", "检查更新",
    ),

    // updates
    "update.title" to entry(
        "Update available", "มีเวอร์ชันใหม่พร้อมอัปเดต", "新しいアップデートがあります", "새 업데이트가 있습니다", "发现新版本",
    ),
    "update.versionArrow" to entry(
        "v%1\$s → v%2\$s", "v%1\$s → v%2\$s", "v%1\$s → v%2\$s", "v%1\$s → v%2\$s", "v%1\$s → v%2\$s",
    ),
    "update.notesEmpty" to entry(
        "A new version of Vivian is ready to install.",
        "มี Vivian เวอร์ชันใหม่พร้อมให้ติดตั้งแล้ว",
        "新しいバージョンの Vivian をインストールできます。",
        "새 버전의 Vivian을 설치할 수 있어요.",
        "新版本 Vivian 已准备好安装。",
    ),
    "update.downloadBtn" to entry("Update", "อัปเดต", "アップデート", "업데이트", "更新"),
    "update.laterBtn" to entry("Later", "ไว้ทีหลัง", "あとで", "나중에", "稍后"),
    "update.cancelBtn" to entry("Cancel", "ยกเลิก", "キャンセル", "취소", "取消"),
    "update.retryBtn" to entry("Retry", "ลองใหม่", "再試行", "다시 시도", "重试"),
    "update.installBtn" to entry("Install now", "ติดตั้งเลย", "今すぐインストール", "지금 설치", "立即安装"),
    "update.openSettingsBtn" to entry(
        "Open Settings", "ไปที่ตั้งค่า", "設定を開く", "설정 열기", "打开设置",
    ),
    "update.downloadingTitle" to entry(
        "Downloading update", "กำลังดาวน์โหลดอัปเดต", "アップデートをダウンロード中", "업데이트 다운로드 중", "正在下载更新",
    ),
    "update.preparingDownload" to entry(
        "Starting download…", "กำลังเริ่มดาวน์โหลด…", "ダウンロードを開始しています…", "다운로드 시작 중…", "正在开始下载…",
    ),
    "update.permissionTitle" to entry(
        "Allow app installs", "อนุญาตให้ติดตั้งแอป", "アプリのインストールを許可", "앱 설치 허용", "允许安装应用",
    ),
    "update.permissionBody" to entry(
        "Android requires permission for Vivian to install APK updates from this source. Tap Open Settings, turn on \"Allow from this source\", then return to Vivian.",
        "Android ต้องให้สิทธิ์แอป Vivian ในการติดตั้งไฟล์ APK ก่อน กด \"ไปที่ตั้งค่า\" เปิดอนุญาตจากแหล่งนี้ แล้วกลับมาที่แอปเพื่อติดตั้งต่ออัตโนมัติ",
        "APK アップデートをインストールするには、設定でこのアプリからのインストールを許可する必要があります。「設定を開く」から許可をオンにして戻ってください。",
        "APK 업데이트를 설치하려면 설정에서 이 출처의 앱 설치를 허용해야 합니다. '설정 열기'를 눌러 허용한 뒤 돌아오세요.",
        "Android 需要授予 Vivian 安装 APK 更新的权限。点击“打开设置”并开启“允许来自此来源的应用”，然后返回即可继续安装。",
    ),
    "update.permissionDenied" to entry(
        "Permission wasn't enabled yet — open Settings and turn it on to continue installing.",
        "ยังไม่ได้เปิดสิทธิ์ติดตั้ง — กรุณากดไปที่ตั้งค่าแล้วเปิดอนุญาตเพื่อติดตั้งต่อ",
        "権限がまだ有効になっていません。設定を開いて許可をオンにしてください。",
        "아직 권한이 허용되지 않았습니다. 설정에서 허용을 켜주세요.",
        "尚未开启安装权限 — 请打开设置并开启以继续安装。",
    ),
    "update.readyTitle" to entry(
        "Ready to install", "พร้อมติดตั้งแล้ว", "インストールの準備ができました", "설치 준비 완료", "准备安装",
    ),
    "update.readyBody" to entry(
        "Vivian v%s has been downloaded. Tap Install now to open the Android installer.",
        "ดาวน์โหลด Vivian v%s เสร็จแล้ว กด \"ติดตั้งเลย\" เพื่อเปิดหน้าติดตั้งของระบบ",
        "Vivian v%s のダウンロードが完了しました。「今すぐインストール」をタップしてください。",
        "Vivian v%s 다운로드가 완료되었습니다. '지금 설치'를 눌러 설치를 진행하세요.",
        "Vivian v%s 已下载完成。点击“立即安装”以打开系统安装界面。",
    ),
    "update.errorTitle" to entry(
        "Update failed", "อัปเดตไม่สำเร็จ", "アップデートに失敗しました", "업데이트 실패", "更新失败",
    ),
    "update.errOffline" to entry(
        "Couldn't reach GitHub — check your internet connection and try again.",
        "เชื่อมต่อ GitHub ไม่ได้ — กรุณาตรวจสอบอินเทอร์เน็ตแล้วลองใหม่",
        "GitHub に接続できませんでした。インターネット接続を確認して再試行してください。",
        "GitHub에 연결할 수 없습니다. 인터넷 연결을 확인하고 다시 시도하세요.",
        "无法连接 GitHub — 请检查网络连接后重试。",
    ),
    "update.errRateLimit" to entry(
        "GitHub rate limit reached — please try again later.",
        "เรียกเช็กกับ GitHub ถี่เกินไปชั่วคราว — ลองใหม่อีกครั้งภายหลัง",
        "GitHub のリクエスト制限に達しました。しばらくしてからお試しください。",
        "GitHub 요청 제한에 도달했습니다. 잠시 후 다시 시도하세요.",
        "已达到 GitHub 请求限制 — 请稍后再试。",
    ),
    "update.errNoAsset" to entry(
        "A newer release exists on GitHub, but no release APK file is attached yet.",
        "พบเวอร์ชันใหม่บน GitHub แต่ยังไม่มีไฟล์ APK แนบมากับ Release",
        "新しいリリースが見つかりましたが、APK ファイルが添付されていません。",
        "새 릴리스가 있지만 APK 파일이 첨부되어 있지 않습니다.",
        "GitHub 上有新版本，但尚未附加 APK 安装包。",
    ),
    "update.errIncomplete" to entry(
        "The download was interrupted before finishing. Tap Retry to download again.",
        "ดาวน์โหลดไม่ครบเนื่องจากเน็ตหลุดหรือถูกขัดจังหวะ กดลองใหม่เพื่อโหลดอีกครั้ง",
        "ダウンロードが途中で中断されました。再試行してください。",
        "다운로드가 완료되기 전에 중단되었습니다. 다시 시도하세요.",
        "下载在完成前中断，请点击重试。",
    ),
    "update.errChecksum" to entry(
        "The downloaded APK failed verification and was removed for safety.",
        "ไฟล์ APK ที่โหลดมาไม่ผ่านการตรวจสอบความถูกต้อง ระบบลบออกเพื่อความปลอดภัยแล้ว",
        "ダウンロードした APK の検証に失敗したため削除しました。",
        "다운로드한 APK 검증에 실패하여 안전을 위해 삭제했습니다.",
        "下载的 APK 未通过校验，已为了安全将其删除。",
    ),
    "update.errDownload" to entry(
        "Couldn't download or open the update package.",
        "ดาวน์โหลดหรือเปิดไฟล์อัปเดตไม่สำเร็จ",
        "アップデートパッケージのダウンロードまたは起動に失敗しました。",
        "업데이트 패키지를 다운로드하거나 열 수 없습니다.",
        "无法下载或打开更新安装包。",
    ),

    // chat
    "chat.type" to entry("Type", "พิมพ์", "入力", "입력", "输入"),
    "chat.mic" to entry("Mic", "ไมค์", "マイク", "마이크", "麦克风"),
    "chat.stop" to entry("Stop", "หยุด", "停止", "정지", "停止"),
    "chat.camera" to entry("Camera", "กล้อง", "カメラ", "카메라", "相机"),
    "chat.mainMenu" to entry("Main menu", "เมนูหลัก", "メインメニュー", "메인 메뉴", "主菜单"),
    "chat.attached" to entry(
        "Image attached", "แนบรูปภาพแล้ว", "画像を添付しました", "이미지 첨부됨", "已附上图片",
    ),
    "chat.retryClose" to entry("Retry ×", "ลองใหม่ ×", "再試行 ×", "다시 시도 ×", "重试 ×"),
    "chat.listening" to entry("Listening… %s", "กำลังฟัง… %s", "聞き取り中… %s", "듣는 중… %s", "正在听… %s"),
    "chat.transcribing" to entry(
        "Vivian is listening to your voice…", "Vivian กำลังฟังเสียง…", "Vivian が声を聞き取っています…",
        "Vivian이 목소리를 듣는 중…", "Vivian 正在听你的声音…",
    ),
    "chat.thinking" to entry(
        "Vivian is thinking…", "Vivian กำลังคิด…", "Vivian が考えています…", "Vivian이 생각 중…", "Vivian 正在思考…",
    ),
    "chat.composerPh" to entry(
        "Type a message to Vivian...", "พิมพ์ข้อความถึง Vivian...", "Vivian へメッセージを入力...",
        "Vivian에게 메시지 입력...", "给 Vivian 输入消息...",
    ),
    "chat.attachImage" to entry(
        "Attach image", "แนบรูปภาพ", "画像を添付", "이미지 첨부", "附上图片",
    ),
    "chat.send" to entry("Send", "ส่งข้อความ", "送信", "보내기", "发送"),
    "chat.micPermission" to entry(
        "Allow the microphone to talk with Vivian",
        "ต้องอนุญาตไมโครโฟนก่อนจึงจะพูดกับ Vivian ได้",
        "Vivian と話すにはマイクを許可してください",
        "Vivian과 대화하려면 마이크를 허용하세요",
        "需要允许麦克风才能和 Vivian 说话",
    ),
    "chat.bubbleYou" to entry("You", "คุณ", "あなた", "나", "你"),
    "chat.imageWord" to entry("Image", "รูปภาพ", "画像", "이미지", "图片"),
    "chat.imageSent" to entry(
        "Sent an image", "ส่งรูปภาพ", "画像を送信", "이미지 전송", "发送图片",
    ),

    // conversations
    "conv.historyTitle" to entry(
        "Conversation history", "ประวัติบทสนทนา", "会話履歴", "대화 기록", "对话历史",
    ),
    "conv.loadingMsgs" to entry(
        "Loading messages…", "กำลังโหลดข้อความ…", "メッセージを読み込み中…", "메시지 불러오는 중…", "正在加载消息…",
    ),
    "conv.emptyMsgs" to entry(
        "No messages in this conversation", "ไม่มีข้อความในบทสนทนานี้",
        "この会話にメッセージはありません", "이 대화에는 메시지가 없어요", "此对话中没有消息",
    ),
    "conv.continue" to entry(
        "Continue chat", "คุยต่อ", "会話を続ける", "이어서 대화", "继续聊天",
    ),
    "conv.deleteTitle" to entry(
        "Delete this conversation?", "ลบบทสนทนานี้?", "この会話を削除しますか？", "이 대화를 삭제할까요?", "删除此对话？",
    ),
    "conv.deleteBody" to entry(
        "All messages in this conversation will be deleted forever. This cannot be undone.",
        "ข้อความทั้งหมดในบทสนทนานี้จะถูกลบถาวร ไม่สามารถกู้คืนได้",
        "この会話のすべてのメッセージが永久に削除されます。元に戻せません。",
        "이 대화의 모든 메시지가 영구히 삭제됩니다. 되돌릴 수 없어요.",
        "此对话中的所有消息将被永久删除。无法恢复。",
    ),
    "conv.searchPh" to entry(
        "Search conversations", "ค้นหาบทสนทนา", "会話を検索", "대화 검색", "搜索对话",
    ),
    "conv.loadingList" to entry(
        "Loading conversations…", "กำลังโหลดบทสนทนา…", "会話を読み込み中…", "대화 불러오는 중…", "正在加载对话…",
    ),
    "conv.noConvs" to entry(
        "No conversations yet — start chatting with Vivian.",
        "ยังไม่มีบทสนทนา — เริ่มคุยกับ Vivian ได้เลย",
        "まだ会話がありません — Vivian と話してみましょう",
        "아직 대화가 없어요 — Vivian과 대화를 시작해 보세요",
        "还没有对话 — 和 Vivian 聊聊吧",
    ),
    "conv.noMatch" to entry(
        "No conversations match your search.", "ไม่มีบทสนทนาที่ตรงกับการค้นหา",
        "検索に一致する会話はありません", "검색과 일치하는 대화가 없어요", "没有匹配的对话",
    ),
    "conv.tapToView" to entry(
        "Tap to view history", "แตะเพื่อดูประวัติ", "タップして履歴を表示", "탭해서 기록 보기", "点按查看历史",
    ),
    "conv.untitled" to entry("Conversation", "บทสนทนา", "会話", "대화", "对话"),

    // data-layer errors
    "err.signInFail" to entry(
        "Sign-in failed — try again", "เข้าสู่ระบบไม่สำเร็จ ลองอีกครั้งนะคะ",
        "ログインに失敗しました。もう一度お試しください", "로그인에 실패했어요. 다시 시도하세요", "登录失败，请重试",
    ),
    "err.verifySent" to entry(
        "Verification link sent to your email — check your inbox before signing in",
        "ส่งลิงก์ยืนยันไปที่อีเมลแล้ว ตรวจสอบกล่องจดหมายก่อนเข้าสู่ระบบนะคะ",
        "確認リンクをメールに送りました。ログイン前に受信箱を確認してください",
        "인증 링크를 이메일로 보냈어요. 로그인 전에 받은 편지함을 확인하세요",
        "验证链接已发送到您的邮箱，请在登录前查收",
    ),
    "err.checkEmail" to entry(
        "Check your email to confirm your account", "ตรวจอีเมลเพื่อยืนยันบัญชีของคุณ",
        "メールを確認してアカウントを認証してください", "이메일을 확인해 계정을 인증하세요", "请查收邮件以确认账户",
    ),
    "err.needTextOrImage" to entry(
        "Type a message or attach an image first", "พิมพ์ข้อความหรือแนบรูปก่อนนะคะ",
        "メッセージを入力するか画像を添付してください", "메시지를 입력하거나 이미지를 첨부하세요", "请输入文字或附加图片",
    ),
    "err.noReply" to entry(
        "Vivian can't reply right now", "Vivian ยังตอบไม่ได้ตอนนี้",
        "Vivian は現在返信できません", "Vivian이 지금은 답장할 수 없어요", "Vivian 现在无法回复",
    ),
    "err.sceneDefault" to entry("Scene", "ฉาก", "シーン", "장면", "场景"),
    "err.modelServiceDown" to entry(
        "The model service is temporarily unavailable", "ระบบโมเดลยังไม่พร้อมใช้งานชั่วคราว",
        "モデルサービスは一時的に利用できません", "모델 서비스를 일시적으로 사용할 수 없어요", "模型服务暂时不可用",
    ),
    "err.invalidPackSize" to entry(
        "Invalid model package size", "ขนาดแพ็กโมเดลไม่ถูกต้อง",
        "モデルパッケージのサイズが不正です", "모델 패키지 크기가 잘못됐어요", "模型包大小无效",
    ),
    "err.downloadFail" to entry(
        "Model download failed — check your connection and retry",
        "ดาวน์โหลดโมเดลไม่สำเร็จ ตรวจสอบอินเทอร์เน็ตแล้วลองใหม่นะคะ",
        "モデルのダウンロードに失敗しました。通信を確認してもう一度お試しください",
        "모델 다운로드에 실패했어요. 인터넷을 확인하고 다시 시도하세요",
        "模型下载失败，请检查网络后重试",
    ),
    "err.downloadIncomplete" to entry(
        "The downloaded model file is incomplete", "ไฟล์โมเดลที่ดาวน์โหลดมาไม่สมบูรณ์",
        "ダウンロードしたモデルファイルが壊れています", "다운로드한 모델 파일이 완전하지 않아요", "下载的模型文件不完整",
    ),
    "err.downloadShort" to entry(
        "Download incomplete — try again", "ดาวน์โหลดโมเดลไม่ครบ ลองอีกครั้งนะคะ",
        "ダウンロードが完了しませんでした。もう一度お試しください", "다운로드가 완료되지 않았어요. 다시 시도하세요", "下载未完成，请重试",
    ),
    "err.storageUnavailable" to entry(
        "Model storage is temporarily unavailable", "ระบบจัดเก็บโมเดลยังใช้ไม่ได้ชั่วคราว",
        "モデルのストレージは一時的に利用できません", "모델 저장소를 일시적으로 사용할 수 없어요", "模型存储暂时不可用",
    ),
    "err.uploadFail" to entry(
        "Model upload failed — check your connection and retry",
        "อัปโหลดโมเดลไม่สำเร็จ ตรวจสอบอินเทอร์เน็ตแล้วลองใหม่นะคะ",
        "モデルのアップロードに失敗しました。通信を確認してもう一度お試しください",
        "모델 업로드에 실패했어요. 인터넷을 확인하고 다시 시도하세요",
        "模型上传失败，请检查网络后重试",
    ),
    "err.imageLoadFail" to entry(
        "Couldn't load the image", "โหลดรูปไม่สำเร็จ",
        "画像を読み込めませんでした", "이미지를 불러오지 못했어요", "图片加载失败",
    ),
    "err.ttsEmpty" to entry(
        "Vivian can't speak right now", "Vivian ยังพูดไม่ได้ตอนนี้",
        "Vivian は現在話せません", "Vivian이 지금은 말할 수 없어요", "Vivian 现在无法说话",
    ),
    "err.connectFail" to entry(
        "Can't reach Vivian — check your connection and retry",
        "เชื่อมต่อ Vivian ไม่ได้ ตรวจสอบอินเทอร์เน็ตแล้วลองใหม่นะคะ",
        "Vivian に接続できません。通信を確認してもう一度お試しください",
        "Vivian에 연결할 수 없어요. 인터넷을 확인하고 다시 시도하세요",
        "无法连接 Vivian，请检查网络后重试",
    ),
    "err.readFail" to entry(
        "Couldn't read the model file — try again", "อ่านไฟล์โมเดลไม่สำเร็จ ลองอีกครั้งนะคะ",
        "モデルファイルを読み込めませんでした。もう一度お試しください", "모델 파일을 읽지 못했어요. 다시 시도하세요", "读取模型文件失败，请重试",
    ),
    "err.sessionExpired" to entry(
        "Session expired — please sign in again", "เซสชันหมดอายุ กรุณาเข้าสู่ระบบใหม่",
        "セッションが期限切れです。再ログインしてください", "세션이 만료됐어요. 다시 로그인하세요", "会话已过期，请重新登录",
    ),
    "err.badCredentials" to entry(
        "Wrong email or password", "อีเมลหรือรหัสผ่านไม่ถูกต้อง",
        "メールアドレスまたはパスワードが違います", "이메일 또는 비밀번호가 틀렸어요", "邮箱或密码不正确",
    ),
    "err.emailUnconfirmed" to entry(
        "Email not confirmed — confirm it and sign in again",
        "ยังไม่ได้ยืนยันอีเมล กรุณายืนยันแล้วเข้าสู่ระบบอีกครั้ง",
        "メール未認証です。認証後にもう一度ログインしてください",
        "이메일 인증이 안 됐어요. 인증 후 다시 로그인하세요",
        "邮箱尚未验证，请验证后重新登录",
    ),
    "err.badEmail" to entry(
        "That email isn't valid", "อีเมลไม่ถูกต้อง",
        "メールアドレスが正しくありません", "이메일이 올바르지 않아요", "邮箱无效",
    ),
    "err.shortPassword" to entry(
        "Password must be at least 8 characters", "รหัสผ่านต้องมีอย่างน้อย 8 ตัวอักษร",
        "パスワードは8文字以上で入力してください", "비밀번호는 8자 이상이어야 해요", "密码至少需要 8 个字符",
    ),
    "err.turnstile" to entry(
        "Bot protection is on — sign in with Google instead",
        "เซิร์ฟเวอร์เปิดระบบกันบอตอยู่ กรุณาเข้าสู่ระบบด้วย Google แทนนะคะ",
        "ボット対策が有効です。Google ログインをご利用ください",
        "봇 차단이 켜져 있어요. Google 로그인을 이용하세요",
        "已开启人机验证，请改用 Google 登录",
    ),
    "err.rateLimited" to entry(
        "A bit too fast — try again in a moment", "ช้าไปนิดนึงนะคะ ลองอีกครั้งในอีกสักครู่",
        "少し速すぎます。しばらくしてからもう一度お試しください", "조금 빨랐어요. 잠시 후 다시 시도하세요", "有点太快了，请稍后再试",
    ),
    "err.searchDown" to entry(
        "Search is unavailable right now", "ระบบค้นหาขัดข้อง ตอนนี้ใช้ไม่ได้",
        "検索機能は現在利用できません", "검색 기능을 지금 사용할 수 없어요", "搜索功能暂不可用",
    ),
    "err.chatDown" to entry(
        "Chat is temporarily unavailable", "ระบบสนทนายังไม่พร้อมใช้งานชั่วคราว",
        "チャットは一時的に利用できません", "채팅을 일시적으로 사용할 수 없어요", "聊天功能暂时不可用",
    ),
    "err.historyDown" to entry(
        "Chat history is temporarily unavailable", "ประวัติบทสนทนายังใช้งานไม่ได้ชั่วคราว",
        "チャット履歴は一時的に利用できません", "채팅 기록을 일시적으로 사용할 수 없어요", "聊天记录暂时不可用",
    ),
    "err.convDeleted" to entry(
        "This conversation was deleted — start a new one", "บทสนทนานี้ถูกลบไปแล้ว เริ่มบทสนทนาใหม่นะคะ",
        "この会話は削除されました。新しい会話を始めてください", "이 대화는 삭제됐어요. 새 대화를 시작하세요", "此对话已删除，请开始新对话",
    ),
    "err.scenesFull" to entry(
        "Scene library is full (50) — delete an old scene first", "คลังฉากเต็มแล้ว (50 ฉาก) ลบฉากเก่าก่อนนะคะ",
        "シーンが満杯です（50件）。古いシーンを削除してください", "장면이 가득 찼어요 (50개). 오래된 장면을 먼저 지우세요", "场景库已满（50 个），请先删除旧场景",
    ),
    "err.sceneLabel" to entry(
        "Scene name must be 1-50 characters without special symbols",
        "ตั้งชื่อฉาก 1-50 ตัวอักษร โดยไม่ใช้สัญลักษณ์พิเศษ",
        "シーン名は記号なしで1〜50文字で入力してください",
        "장면 이름은 특수문자 없이 1-50자로 지으세요",
        "场景名称需为 1-50 个字符，且不含特殊符号",
    ),
    "err.imageSize" to entry(
        "Images must be under 8 MB", "รูปต้องมีขนาดไม่เกิน 8 MB",
        "画像は8 MB 未満にしてください", "이미지는 8 MB 미만이어야 해요", "图片不得超过 8 MB",
    ),
    "err.imageType" to entry(
        "Only JPG, PNG, WebP or AVIF images are supported", "ใช้ได้เฉพาะรูป JPG, PNG, WebP หรือ AVIF",
        "JPG・PNG・WebP・AVIF のみ対応しています", "JPG, PNG, WebP, AVIF 이미지만 지원해요", "仅支持 JPG、PNG、WebP 或 AVIF 图片",
    ),
    "err.pickImage" to entry(
        "Pick an image or paste an image link first", "เลือกรูปหรือใส่ลิงก์รูปก่อนนะคะ",
        "画像を選択するか画像リンクを入力してください", "이미지를 고르거나 이미지 링크를 먼저 입력하세요", "请先选择图片或输入图片链接",
    ),
    "err.sceneNotFound" to entry(
        "This scene wasn't found — it may have been deleted", "ไม่พบฉากนี้ อาจถูกลบไปแล้ว",
        "このシーンが見つかりません。削除された可能性があります", "이 장면을 찾을 수 없어요. 삭제됐을 수 있어요", "未找到该场景，可能已被删除",
    ),
    "err.sceneChanged" to entry(
        "The scene was changed on another device — try again", "ฉากถูกแก้ไขจากอุปกรณ์อื่น ลองอีกครั้งนะคะ",
        "シーンが別の端末で変更されました。もう一度お試しください", "다른 기기에서 장면이 변경됐어요. 다시 시도하세요", "场景已在其他设备上修改，请重试",
    ),
    "err.sceneServiceDown" to entry(
        "The scene service is temporarily unavailable", "ระบบฉากยังใช้งานไม่ได้ชั่วคราว",
        "シーン機能は一時的に利用できません", "장면 기능을 일시적으로 사용할 수 없어요", "场景功能暂时不可用",
    ),
    "err.badImage" to entry(
        "This image won't work — try another one", "รูปนี้ใช้ไม่ได้ ลองรูปอื่นนะคะ",
        "この画像は使えません。別の画像をお試しください", "이 이미지는 사용할 수 없어요. 다른 이미지를 시도하세요", "这张图片无法使用，请换一张",
    ),
    "err.memoryLength" to entry(
        "Memories must be 1-500 characters", "ความจำต้องมีความยาว 1-500 ตัวอักษร",
        "記憶は1〜500文字で入力してください", "기억은 1-500자로 입력하세요", "记忆长度需为 1-500 个字符",
    ),
    "err.memoryDbDown" to entry(
        "The memory system is temporarily unavailable", "ระบบความจำยังไม่พร้อมใช้งานชั่วคราว",
        "記憶システムは一時的に利用できません", "기억 시스템을 일시적으로 사용할 수 없어요", "记忆系统暂时不可用",
    ),
    "err.badModelPack" to entry(
        "This model pack isn't valid", "แพ็กโมเดลนี้ไม่ถูกต้อง",
        "このモデルパックは不正です", "이 모델 팩은 잘못됐어요", "此模型包无效",
    ),
    "err.modelDownloadFail" to entry(
        "Model download failed — try again", "ดาวน์โหลดโมเดลไม่สำเร็จ ลองอีกครั้งนะคะ",
        "モデルのダウンロードに失敗しました。もう一度お試しください", "모델 다운로드에 실패했어요. 다시 시도하세요", "模型下载失败，请重试",
    ),
    "err.modelNotFound" to entry(
        "This model pack wasn't found — it may have been deleted", "ไม่พบแพ็กโมเดลนี้ อาจถูกลบไปแล้ว",
        "このモデルパックが見つかりません。削除された可能性があります", "이 모델 팩을 찾을 수 없어요. 삭제됐을 수 있어요", "未找到此模型包，可能已被删除",
    ),
    "err.forbidden" to entry(
        "This account isn't allowed to use the service", "บัญชีนี้ไม่ได้รับอนุญาตให้เข้าใช้งาน",
        "このアカウントは利用が許可されていません", "이 계정은 서비스 이용이 허가되지 않았어요", "此账户无权使用该服务",
    ),
    "err.notFound" to entry(
        "The requested data wasn't found", "ไม่พบข้อมูลที่ต้องการ",
        "要求されたデータが見つかりません", "요청한 데이터를 찾을 수 없어요", "未找到所需数据",
    ),
    "err.unavailable" to entry(
        "Vivian is temporarily unavailable", "Vivian ยังไม่พร้อมใช้งานชั่วคราว",
        "Vivian は一時的に利用できません", "Vivian을 일시적으로 사용할 수 없어요", "Vivian 暂时不可用",
    ),
    "err.genericCode" to entry(
        "Something went wrong (%1\$d) — try again", "เกิดข้อผิดพลาด (%1\$d) ลองอีกครั้งนะคะ",
        "エラーが発生しました (%1\$d)。もう一度お試しください", "오류가 발생했어요 (%1\$d). 다시 시도하세요", "出错了 (%1\$d)，请重试",
    ),

    // login
    "login.welcome" to entry(
        "Welcome back", "ยินดีต้อนรับกลับ", "おかえりなさい", "다시 오신 것을 환영해요", "欢迎回来",
    ),
    "login.awaiting" to entry(
        "Vivian is waiting for you", "วิเวียนรอคุณอยู่", "Vivian が待っています", "Vivian이 기다리고 있어요", "Vivian 在等你",
    ),
    "login.intro" to entry(
        "Chat with Vivian by text or voice; all your memories are kept safe",
        "คุยกับวิเวียนด้วยข้อความหรือเสียง ทุกความทรงจำของคุณจะถูกเก็บไว้อย่างปลอดภัย",
        "テキストや音声で Vivian と会話でき、すべての記憶は安全に保存されます",
        "텍스트나 음성으로 Vivian과 대화하고, 모든 기억은 안전하게 보관돼요",
        "用文字或语音和 Vivian 聊天，所有记忆都会安全保存",
    ),
    "login.signIn" to entry("Sign in", "เข้าสู่ระบบ", "ログイン", "로그인", "登录"),
    "login.signUp" to entry("Register", "สมัครสมาชิก", "新規登録", "회원가입", "注册"),
    "login.email" to entry("Email", "อีเมล", "メールアドレス", "이메일", "邮箱"),
    "login.password" to entry("Password", "รหัสผ่าน", "パスワード", "비밀번호", "密码"),
    "login.hide" to entry("Hide", "ซ่อน", "隠す", "숨기기", "隐藏"),
    "login.show" to entry("Show", "ดู", "表示", "보기", "显示"),
    "login.createAccount" to entry(
        "Create account", "สร้างบัญชี", "アカウント作成", "계정 만들기", "创建账号",
    ),
    "login.signUpNote" to entry(
        "We'll email you a confirmation link; confirm before signing in",
        "เราจะส่งลิงก์ยืนยันไปที่อีเมลของคุณ ยืนยันแล้วจึงเข้าสู่ระบบได้",
        "確認リンクをメールで送ります。確認後にログインできます",
        "확인 링크를 이메일로 보낼게요. 확인 후 로그인할 수 있어요",
        "我们会发送确认链接到你的邮箱，确认后即可登录",
    ),
    "login.or" to entry("or", "หรือ", "または", "또는", "或"),
    "login.google" to entry(
        "Continue with Google", "ดำเนินการต่อด้วย Google", "Google で続行", "Google로 계속하기", "使用 Google 继续",
    ),
    "login.googleNote" to entry(
        "Finish the steps in the browser and this app brings you back automatically",
        "ทำขั้นตอนในเบราว์เซอร์ให้เสร็จ แล้วกลับมาที่แอปนี้ ระบบจะพากลับเองอัตโนมัติ",
        "ブラウザで手順を終えると、このアプリへ自動的に戻ります",
        "브라우저에서 단계를 마치면 이 앱으로 자동으로 돌아와요",
        "在浏览器完成步骤后，会自动返回本应用",
    ),
    "login.haveToken" to entry(
        "Have a token? Paste it", "มีโทเคนอยู่แล้ว? วางโทเคน", "トークンをお持ちですか？貼り付けてください",
        "토큰이 있나요? 붙여넣으세요", "有令牌？粘贴它",
    ),
    "login.help" to entry(
        "Sign-in help", "ความช่วยเหลือในการเข้าสู่ระบบ", "ログインのヘルプ", "로그인 도움말", "登录帮助",
    ),
    "login.hideHelp" to entry(
        "Hide help", "ซ่อนความช่วยเหลือ", "ヘルプを隠す", "도움말 숨기기", "隐藏帮助",
    ),
    "login.helpToken" to entry(
        "If Google doesn't bring you back automatically, use a token from the browser instead",
        "ถ้า Google ไม่พากลับมาแอปอัตโนมัติ ให้ใช้โทเคนจากเบราว์เซอร์แทน",
        "Google が自動的に戻らない場合は、ブラウザのトークンをご利用ください",
        "Google이 자동으로 돌아가지 않으면 브라우저의 토큰을 사용하세요",
        "如果 Google 没有自动返回，请改用浏览器中的令牌",
    ),
    "login.private" to entry(
        "Only you and Vivian", "เฉพาะคุณและวิเวียนเท่านั้น", "あなただけと Vivian", "당신과 Vivian만", "只有你和 Vivian",
    ),
    "login.pasteTitle" to entry(
        "Paste session token", "วางโทเคนเซสชัน", "セッショントークンを貼り付け", "세션 토큰 붙여넣기", "粘贴会话令牌",
    ),
    "login.pasteNote" to entry(
        "Plain tokens and messages containing Bearer both work",
        "รองรับทั้งโทเคนล้วน ๆ และข้อความที่มีคำว่า Bearer",
        "トークンのみでも、Bearer を含むテキストでも動作します",
        "토큰만 있어도, Bearer가 포함된 텍스트도 가능해요",
        "纯令牌或包含 Bearer 的文本都可以",
    ),
    "login.helpStep1" to entry(
        "Open vivianlabs.vercel.app/login in a browser and sign in with Google",
        "เปิด vivianlabs.vercel.app/login ในเบราว์เซอร์แล้วเข้าสู่ระบบด้วย Google",
        "ブラウザで vivianlabs.vercel.app/login を開き、Google でログインしてください",
        "브라우저에서 vivianlabs.vercel.app/login 을 열고 Google로 로그인하세요",
        "在浏览器中打开 vivianlabs.vercel.app/login 并使用 Google 登录",
    ),
    "login.helpStep2" to entry(
        "Open the DevTools console and type localStorage.getItem(\"vivian_auth_token\")",
        "เปิด DevTools คอนโซล แล้วพิมพ์ localStorage.getItem(\"vivian_auth_token\")",
        "DevTools コンソールを開き localStorage.getItem(\"vivian_auth_token\") と入力",
        "DevTools 콘솔을 열고 localStorage.getItem(\"vivian_auth_token\") 을 입력하세요",
        "打开 DevTools 控制台并输入 localStorage.getItem(\"vivian_auth_token\")",
    ),
    "login.helpStep3" to entry(
        "Copy the token, come back to this app, then tap \"Paste token\"",
        "คัดลอกโทเคนที่ได้ กลับมาแอปนี้ แล้วกด \"วางโทเคน\"",
        "トークンをコピーしてアプリに戻り「トークンを貼り付け」をタップ",
        "토큰을 복사해 앱으로 돌아와 \"토큰 붙여넣기\"를 누르세요",
        "复制令牌后返回此应用，然后点按“粘贴令牌”",
    ),

    // scenes
    "scene.gallery" to entry("Scene library", "คลังฉาก", "シーンライブラリ", "장면 보관함", "场景库"),
    "scene.add" to entry("Add scene", "เพิ่มฉาก", "シーンを追加", "장면 추가", "添加场景"),
    "scene.stageDefault" to entry(
        "Vivian's default stage", "เวทีเริ่มต้นของ Vivian", "Vivian の初期ステージ",
        "Vivian의 기본 무대", "Vivian 的默认舞台",
    ),
    "scene.noneSelected" to entry(
        "No scene selected", "ยังไม่ได้เลือกฉาก", "シーン未選択", "장면 미선택", "未选择场景",
    ),
    "scene.current" to entry(
        "Current scene", "ฉากปัจจุบัน", "現在のシーン", "현재 장면", "当前场景",
    ),
    "scene.auto" to entry("Auto", "อัตโนมัติ", "自動", "자동", "自动"),
    "scene.manual" to entry("Picked", "เลือกเอง", "手動", "직접 선택", "手动"),
    "scene.closeTile" to entry("Close scene", "ปิดฉาก", "シーンを閉じる", "장면 끄기", "关闭场景"),
    "scene.useDefault" to entry(
        "Use the default stage", "ใช้เวทีเริ่มต้น", "初期ステージを使う", "기본 무대 사용", "使用默认舞台",
    ),
    "scene.deleteTile" to entry(
        "Delete scene", "ลบฉาก", "シーンを削除", "장면 삭제", "删除场景",
    ),
    "scene.deleteTitle" to entry(
        "Delete this scene?", "ลบฉากนี้?", "このシーンを削除しますか？", "이 장면을 삭제할까요?", "删除此场景？",
    ),
    "scene.deleteBody" to entry(
        "\"%s\" will be removed from your scene library",
        "\"%s\" จะถูกลบออกจากคลังฉากของคุณ",
        "「%s」をシーンライブラリから削除します",
        "\"%s\" 을(를) 장면 보관함에서 삭제해요",
        "将从场景库中删除“%s”",
    ),
    "scene.addTitle" to entry(
        "Add a new scene", "เพิ่มฉากใหม่", "新しいシーンを追加", "새 장면 추가", "添加新场景",
    ),
    "scene.tabUpload" to entry(
        "Upload image", "อัปโหลดรูป", "画像をアップロード", "이미지 업로드", "上传图片",
    ),
    "scene.tabLink" to entry(
        "Image link", "ลิงก์รูป", "画像リンク", "이미지 링크", "图片链接",
    ),
    "scene.namePh" to entry(
        "Scene name, e.g. bedroom at dusk", "ชื่อฉาก เช่น ห้องนอนยามค่ำ",
        "シーン名（例：夜の寝室）", "장면 이름 (예: 밤의 침실)", "场景名称，如夜晚的卧室",
    ),
    "scene.pickImage" to entry(
        "Pick an image (max 8 MB)", "เลือกรูป (ไม่เกิน 8 MB)",
        "画像を選択（最大 8 MB）", "이미지 선택 (최대 8 MB)", "选择图片（最大 8 MB）",
    ),
    "scene.pickedImage" to entry(
        "Image picked · tap to change", "เลือกรูปแล้ว · แตะเพื่อเปลี่ยน",
        "画像を選択済み · タップで変更", "이미지 선택됨 · 탭하여 변경", "已选图片 · 点按可更改",
    ),
    "scene.note" to entry(
        "The image is processed and kept in your scene library",
        "รูปจะถูกประมวลผลและเก็บไว้ในคลังฉากของคุณ",
        "画像は処理してシーンライブラリに保存します",
        "이미지는 처리 후 장면 보관함에 저장돼요",
        "图片会被处理并保存在你的场景库中",
    ),
    "scene.addConfirm" to entry("Add", "เพิ่ม", "追加", "추가", "添加"),

    // toasts
    "toast.enterEmailPassword" to entry(
        "Enter your email and password first", "กรอกอีเมลและรหัสผ่านก่อนนะคะ",
        "先にメールとパスワードを入力してください", "먼저 이메일과 비밀번호를 입력하세요", "请先输入邮箱和密码",
    ),
    "toast.enterEmailPassword8" to entry(
        "Enter an email and a password of at least 8 characters",
        "กรอกอีเมล และรหัสผ่านอย่างน้อย 8 ตัวอักษร",
        "メールと8文字以上のパスワードを入力してください",
        "이메일과 8자 이상 비밀번호를 입력하세요",
        "请输入邮箱和至少 8 位的密码",
    ),
    "toast.pasteToken" to entry(
        "Paste a token first", "วางโทเคนก่อนนะคะ", "先にトークンを貼り付けてください", "먼저 토큰을 붙여넣으세요", "请先粘贴令牌",
    ),
    "toast.googleFailed" to entry(
        "Google sign-in failed — try again, or use email and password",
        "เข้าสู่ระบบด้วย Google ไม่สำเร็จ ลองอีกครั้ง หรือใช้อีเมลและรหัสผ่าน",
        "Google ログインに失敗しました。再試行するかメールでログインしてください",
        "Google 로그인에 실패했어요. 다시 시도하거나 이메일로 로그인하세요",
        "Google 登录失败 — 请重试，或使用邮箱密码登录",
    ),
    "toast.serviceDown" to entry(
        "Sign-in service is temporarily unavailable — try again later",
        "บริการเข้าสู่ระบบไม่พร้อมใช้งานชั่วคราว ลองอีกครั้งภายหลัง",
        "ログインサービスが一時的に利用できません。後でもう一度お試しください",
        "로그인 서비스가 일시적으로 사용할 수 없어요. 나중에 다시 시도하세요",
        "登录服务暂时不可用 — 请稍后再试",
    ),
    "toast.googleFailedCode" to entry(
        "Google sign-in failed (%s)", "เข้าสู่ระบบด้วย Google ไม่สำเร็จ (%s)",
        "Google ログインに失敗しました（%s）", "Google 로그인 실패 (%s)", "Google 登录失败（%s）",
    ),
    "toast.openImage" to entry(
        "Couldn't open this image — try another one",
        "เปิดรูปนี้ไม่ได้ ลองรูปอื่นนะคะ",
        "この画像を開けませんでした。別の画像をお試しください",
        "이 이미지를 열 수 없어요. 다른 이미지를 시도하세요",
        "无法打开这张图片 — 试试别的图片",
    ),
    "toast.micDenied" to entry(
        "Couldn't open the microphone — check the permission",
        "เปิดไมโครโฟนไม่ได้ ตรวจสอบสิทธิ์การใช้งาน",
        "マイクを開けませんでした。権限を確認してください",
        "마이크를 열 수 없어요. 권한을 확인하세요",
        "无法打开麦克风 — 请检查权限",
    ),
    "toast.silence" to entry(
        "Didn't hear anything — try again", "ไม่ได้ยินเสียงเลย ลองอีกครั้งนะคะ",
        "何も聞こえませんでした。もう一度お試しください", "아무것도 들리지 않았어요. 다시 시도하세요", "没有听到声音 — 再试一次",
    ),
    "toast.unclear" to entry(
        "Didn't hear you clearly — try again", "ไม่ได้ยินเสียงชัด ๆ ลองอีกครั้งนะคะ",
        "声がはっきり聞こえませんでした。もう一度お試しください", "목소리가 잘 들리지 않았어요. 다시 시도하세요", "没有听清 — 再试一次",
    ),
    "toast.deletedConv" to entry(
        "Conversation deleted", "ลบบทสนทนาแล้ว", "会話を削除しました", "대화를 삭제했어요", "已删除对话",
    ),
    "toast.summaryDone" to entry(
        "Memory summary created", "สรุปความจำเรียบร้อยแล้ว", "記憶の要約を作成しました", "기억 요약을 만들었어요", "已生成记忆摘要",
    ),
    "toast.summarySaved" to entry(
        "Memory summary saved", "บันทึกสรุปความจำแล้ว", "記憶の要約を保存しました", "기억 요약을 저장했어요", "已保存记忆摘要",
    ),
    "toast.writeMemory" to entry(
        "Write a memory first", "พิมพ์ความทรงจำก่อนนะคะ", "先に記憶を入力してください", "먼저 기억을 입력하세요", "请先输入记忆内容",
    ),
    "toast.memorySaved" to entry(
        "Memory saved", "บันทึกความทรงจำแล้ว", "記憶を保存しました", "기억을 저장했어요", "已保存记忆",
    ),
    "toast.memoryDeleted" to entry(
        "Memory deleted", "ลบความทรงจำแล้ว", "記憶を削除しました", "기억을 삭제했어요", "已删除记忆",
    ),
    "toast.sceneName" to entry(
        "Set a scene name of 1-50 characters first", "ตั้งชื่อฉาก 1-50 ตัวอักษรก่อนนะคะ",
        "先に1〜50文字のシーン名を設定してください", "먼저 1-50자 장면 이름을 설정하세요", "请先设置 1-50 个字符的场景名",
    ),
    "toast.sceneUrl" to entry(
        "Enter an image link starting with http(s)", "ใส่ลิงก์รูปภาพที่ขึ้นต้นด้วย http(s)",
        "http(s) で始まる画像リンクを入力してください", "http(s)로 시작하는 이미지 링크를 입력하세요", "请输入以 http(s) 开头的图片链接",
    ),
    "toast.sceneAdded" to entry("Scene added", "เพิ่มฉากแล้ว", "シーンを追加しました", "장면을 추가했어요", "已添加场景"),
    "toast.sceneOff" to entry("Scene off", "ปิดฉากแล้ว", "シーンをオフにしました", "장면을 껐어요", "已关闭场景"),
    "toast.sceneChanged" to entry(
        "Scene changed", "เปลี่ยนฉากแล้ว", "シーンを変更しました", "장면을 바꿨어요", "已更换场景",
    ),
    "toast.sceneReadFail" to entry(
        "Couldn't read the image, or the file is over 8 MB", "อ่านรูปไม่ได้ หรือไฟล์ใหญ่เกิน 8 MB",
        "画像を読めないか、ファイルが8 MBを超えています", "이미지를 읽을 수 없거나 파일이 8 MB를 넘어요", "无法读取图片，或文件超过 8 MB",
    ),
    "toast.sceneDeleted" to entry(
        "Scene deleted", "ลบฉากแล้ว", "シーンを削除しました", "장면을 삭제했어요", "已删除场景",
    ),
    "toast.modelReloaded" to entry(
        "Model reloaded", "โหลดโมเดลใหม่แล้ว", "モデルを再読み込みしました", "모델을 다시 로드했어요", "已重新加载模型",
    ),
    "toast.posReset" to entry(
        "Position and zoom reset", "รีเซ็ตตำแหน่งและซูมแล้ว", "位置とズームをリセットしました", "위치와 줌을 초기화했어요", "已重置位置和缩放",
    ),
    "toast.uploadSynced" to entry(
        "Uploaded and synced model \"%s\"", "อัปโหลดและซิงก์โมเดล \"%s\" แล้ว",
        "モデル \"%s\" をアップロードして同期しました", "모델 \"%s\"을(를) 업로드하고 동기화했어요", "已上传并同步模型 “%s”",
    ),
    "toast.modelSynced" to entry(
        "Synced model \"%s\"", "ซิงก์โมเดล \"%s\" แล้ว", "モデル \"%s\" を同期しました",
        "모델 \"%s\"을(를) 동기화했어요", "已同步模型 “%s”",
    ),
    "toast.modelSelected" to entry(
        "Model selected", "เลือกโมเดลแล้ว", "モデルを選択しました", "모델을 선택했어요", "已选择模型",
    ),
    "toast.packDeleted" to entry(
        "Model pack deleted", "ลบแพ็กโมเดลแล้ว", "モデルパックを削除しました", "모델 팩을 삭제했어요", "已删除模型包",
    ),
    "toast.openZip" to entry(
        "Couldn't open the file", "เปิดไฟล์ไม่สำเร็จ", "ファイルを開けませんでした", "파일을 열 수 없어요", "无法打开文件",
    ),
    "toast.zipTooBig" to entry(
        "The file must be a .zip of at most 512 MB", "ไฟล์ต้องเป็น .zip ขนาดไม่เกิน 512 MB",
        "ファイルは512 MB以下の .zip である必要があります", "파일은 512 MB 이하의 .zip이어야 해요", "文件必须是不超过 512 MB 的 .zip",
    ),
    "toast.instructionsTooLong" to entry(
        "Write at most %d characters", "เขียนได้ไม่เกิน %d ตัวอักษร",
        "%d 文字まで書けます", "최대 %d자까지 쓸 수 있어요", "最多可写 %d 个字符",
    ),
    "toast.instructionsSaved" to entry(
        "Instructions saved", "บันทึกคำสั่งแล้ว", "指示を保存しました", "지시를 저장했어요", "已保存指令",
    ),
    "toast.sameAddress" to entry(
        "Already using this address", "ใช้ที่อยู่นี้อยู่แล้ว", "このアドレスは使用中です", "이미 이 주소를 사용 중이에요", "已在使用此地址",
    ),
    "toast.serverChanged" to entry(
        "Server changed", "เปลี่ยนเซิร์ฟเวอร์แล้ว", "サーバーを変更しました", "서버를 변경했어요", "已更换服务器",
    ),
    "toast.resetDone" to entry(
        "Vivian reset", "รีเซ็ต Vivian แล้ว", "Vivian をリセットしました", "Vivian을 초기화했어요", "已重置 Vivian",
    ),
    "toast.genericError" to entry(
        "Something went wrong — try again", "เกิดข้อผิดพลาด ลองอีกครั้งนะคะ",
        "問題が発生しました。もう一度お試しください", "문제가 발생했어요. 다시 시도하세요", "出错了 — 请重试",
    ),
    "toast.modelUnloaded" to entry(
        "Unloaded model", "ถอดโมเดลออกแล้ว", "モデルを切り離しました", "모델을 언로드했어요", "已卸载模型",
    ),
    "toast.modelDeviceDeleted" to entry(
        "Removed the model from this device", "ลบโมเดลในเครื่องแล้ว",
        "端末からモデルを削除しました", "이 기기에서 모델을 삭제했어요", "已从本设备删除模型",
    ),
    "toast.modelCloudDeleted" to entry(
        "Deleted the model from cloud", "ลบโมเดลจากคลาวด์แล้ว",
        "クラウドからモデルを削除しました", "클라우드에서 모델을 삭제했어요", "已从云端删除模型",
    ),
    "update.errChannelUnavailable" to entry(
        "The release channel is unavailable. Vivian could not check for updates.",
        "ยังเข้าถึงช่องทางเผยแพร่ไม่ได้ จึงยังตรวจสอบอัปเดตไม่ได้",
        "リリースチャンネルにアクセスできず、更新を確認できません。",
        "릴리스 채널에 연결할 수 없어 업데이트를 확인하지 못했어요.",
        "暂时无法访问发布渠道，无法检查更新。",
    ),
    "update.errPreviewBuild" to entry(
        "This preview build does not receive in-app updates.",
        "ตัวทดลองนี้ยังไม่รับอัปเดตจากในแอป",
        "このプレビュー版はアプリ内更新の対象外です。",
        "이 미리보기 버전은 앱 내 업데이트를 받지 않아요.",
        "预览版不接收应用内更新。",
    ),
    "update.errSignIn" to entry(
        "Sign in to Vivian again to check for updates.", "เข้าสู่ระบบ Vivian อีกครั้งก่อนตรวจสอบอัปเดต",
        "更新を確認するには Vivian に再度ログインしてください。", "업데이트를 확인하려면 Vivian에 다시 로그인하세요.", "请重新登录 Vivian 后检查更新。",
    ),
    "toast.upToDate" to entry(
        "You're on the latest version", "ใช้งานเวอร์ชันล่าสุดอยู่แล้ว",
        "最新バージョンを利用中です", "최신 버전을 사용 중이에요", "当前已是最新版本",
    ),
)
