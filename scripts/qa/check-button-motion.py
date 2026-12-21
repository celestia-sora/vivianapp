"""Guard the release UI against adding untuned raw button primitives.
Run: python scripts/qa/check-button-motion.py. Does not prove visual appearance.
"""
import re
from pathlib import Path

root = Path(__file__).resolve().parents[2] / "app/src/main/java"
primitives = re.compile(
    r"\.(?:clickable|combinedClickable|selectable|toggleable|triStateToggleable)\s*(?:\(|\{)"
    r"|\b(?:[A-Za-z]*(?:TextButton|IconButton|OutlinedButton|ElevatedButton|TonalButton|FloatingActionButton)"
    r"|Button|Switch|Checkbox|RadioButton|DropdownMenuItem|NavigationBarItem|NavigationRailItem"
    r"|FilterChip|AssistChip|InputChip|SuggestionChip|Tab)\s*\("
    r"|\b(?:Card|Surface)\s*\(\s*onClick\s*="
)
ignored = {"SpringTextButton", "SpringIconButton"}
intentional = [
    ("ChatScreen.kt", "showMiniMenu = false"),       # full-screen dismiss scrim
    ("ChatScreen.kt", "// swallow taps on empty bar space"),
    ("MainShell.kt", "onClick = { closePanel(Screen.MENU) }"),  # overlay, not a visible button
    ("NativeHistoryDrawer.kt", "onClick = onDismiss"),          # outside-drawer scrim
    ("SettingsScreen.kt", "onCheckedChange = null"),            # already linked to parent row
]
uncovered = []
raw = 0
for path in root.rglob("*.kt"):
    lines = path.read_text(encoding="utf-8").splitlines()
    for i, line in enumerate(lines):
        if line.lstrip().startswith(("//", "*", "import ", "internal fun ", "private fun ", "fun ")):
            continue
        hit = primitives.search(line)
        if not hit or hit.group(0).rstrip("({ ").strip() in ignored:
            continue
        raw += 1
        block = "\n".join(lines[i:i + 18])
        # Sources are always explicitly shared, even when the action lives on a Material node.
        if re.search(r"(?:press|springPress|languagePress|voicePress|cardPress)\.interactions", block):
            continue
        if any(path.name == filename and marker in block for filename, marker in intentional):
            continue
        uncovered.append(f"{path.name}:{i+1}: {line.strip()}")
if uncovered:
    raise SystemExit("Uncovered raw button primitives:\n" + "\n".join(uncovered))
print(f"Spring coverage guard passed ({raw} raw primitive sites checked, including documented non-button exceptions).")
