<!-- Dev-Toolbox — Knowledge Base -->
## Running tools — MANDATORY conventions on Windows

**Always use the PowerShell trampoline pattern.** The `execute_cmd` tool is
unreliable when Python is invoked directly with quoted paths that contain
hyphens. The safe pattern is:

1. Write a short `.ps1` trampoline to the `dev-toolbox/` directory:

```powershell
Set-Location "C:/Users/pkordis/Projects/super-mario-bros-3/dev-toolbox"
python video/extract_frames.py --start 00:10 --end 00:20
```

2. Run it with forward slashes and `-File`:

```
powershell -File C:/Users/pkordis/Projects/super-mario-bros-3/dev-toolbox/run_tool.ps1
```

3. Use a new trampoline filename for each invocation — reusing a previously-run
   filename can cause the tool execution to be silently skipped.

---
