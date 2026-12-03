# Diagrams

All diagrams are written in PlantUML. The `.puml` file is the source of truth;
the PNG in `png/` is an export used in the report and the presentation.

## Workflow
1. Edit the `.puml` file in this folder.
2. Paste its content into https://www.plantuml.com/plantuml to preview.
3. Export as PNG into `png/` with the same base name
   (e.g. `components.puml` → `png/components.png`).
4. Commit the `.puml` and the `.png` together.

Never edit a PNG directly: change the source and export again.

## Naming
- `use-cases-overview.puml` + `use-cases-<module>.puml` (one small diagram per module or pair of modules), `components.puml`, `deployment.puml`
- `domain-<module>.puml` — domain class diagrams (e.g. `domain-training.puml`)
- `pattern-<name>.puml` — one per design pattern (e.g. `pattern-strategy.puml`)
- `seq-<flow>.puml`, `activity-<flow>.puml`, `state-<entity>.puml`
