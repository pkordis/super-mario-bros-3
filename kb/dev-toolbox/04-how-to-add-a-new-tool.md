<!-- Dev-Toolbox — Knowledge Base -->
## How to add a new tool

1. Place the script in the appropriate subdirectory (`video/`, `image/`,
   `animation/`, or `misc/`). Create a new subdirectory if needed.
2. Add `--help` support (use `argparse`).
3. Follow the path conventions below.
4. Add a section to this file under the **Tool catalogue** heading.

### Path conventions for scripts

All scripts resolve project paths relative to their own location. The
`dev-toolbox/` directory is one level below the project root:

```python
import os

TOOLBOX_DIR  = os.path.dirname(os.path.abspath(__file__))      # dev-toolbox/<sub>
TOOLBOX_ROOT = os.path.dirname(TOOLBOX_DIR)                    # dev-toolbox/
PROJECT_ROOT = os.path.dirname(TOOLBOX_ROOT)                   # super-mario-bros-3/
CAPTURES_DIR = os.path.join(PROJECT_ROOT, 'captures')
RESOURCES_DIR = os.path.join(PROJECT_ROOT, 'src', 'main', 'resources')
```

Never hardcode absolute paths. Never write output files into the dasm project
(`~/Projects/smb3dasm`); that project is read-only reference material.

---
