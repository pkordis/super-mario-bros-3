<!-- Dev-Toolbox / Tool catalogue -->
### kb/kb_index.py

Keeps the knowledge base cheap to read. Rebuilds `kb/INDEX.md` (one line per article and per section file, with the
section's first sentence, research sections tagged `[research]`), and with `--split` splits every article over 15000
bytes into one file per `##` section under `kb/<article>/` (sections still over the limit are split again at `###`).
The article keeps its introduction and gets a generated table of contents, so references such as
`kb/note-block.md, "Bounce timeline"` still resolve.

```
python kb/kb_index.py            # rebuild the index after adding or editing KB files
python kb/kb_index.py --split    # also split articles that have grown past the limit
```

- Add new knowledge to the section file it belongs to, or as a new `NN-<slug>.md` file (then add it to the article's
  table of contents by hand), and rerun the script.
- An article already split is never split again; its table of contents is not regenerated.
