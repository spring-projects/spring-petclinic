#!/usr/bin/env sh
# Genera documento/documento-tecnico.pdf a partir de documento-tecnico.md con pandoc
# y la plantilla Eisvogel. Requiere Docker. En Apple Silicon la imagen corre emulada (amd64).
#
# Uso, desde la raíz del repositorio:  sh documento/generar-pdf.sh
set -eu
cd "$(dirname "$0")/.."
docker run --rm --platform linux/amd64 \
  --user "$(id -u):$(id -g)" --env HOME=/tmp \
  --volume "$PWD:/data" --workdir /data/documento \
  pandoc/extra@sha256:71b049124b0a424bdaa89a7efb33c94f1d0fcde0801ebc6942a91bcd089fedbe \
  documento-tecnico.md --output documento-tecnico.pdf \
  --template eisvogel --pdf-engine xelatex --resource-path .:..
echo "PDF generado: documento/documento-tecnico.pdf"
