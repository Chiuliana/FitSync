#!/bin/sh
# Regenerează PNG-urile din sursele PlantUML (necesită doar Docker).
cd "$(dirname "$0")" || exit 1
docker run --rm -v "$PWD":/data plantuml/plantuml -tpng -o png "/data/*.puml"
