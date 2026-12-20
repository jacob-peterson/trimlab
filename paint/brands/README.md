# Brand paint colours

One CSV per brand, named for the brand (`behr.csv`, `sherwin-williams.csv`, `benjamin-moore.csv`), with this header and one colour per row:

```csv
name,code,hex
Creamy,SW 7012,#EFE8DB
```

- `name` is the colour's name as the brand writes it. Quote it if it holds a comma.
- `code` is the brand's colour number. No two rows in a file share a code, ignoring case and spaces.
- `hex` is the sRGB value as `#RRGGBB`.

A brand's file goes in only once its terms allow TrimLab to ship its colours; see "Paint data sources and terms" in `docs/PLAN.md`. No brand allows it yet, so the folder holds no brand files.
