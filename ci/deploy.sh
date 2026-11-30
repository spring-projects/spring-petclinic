#!/usr/bin/env bash
# Faz o deploy local da imagem de release no daemon Docker usado pelo Jenkins.
# Uso: ci/deploy.sh <imagem:tag>
# A imagem anterior só é substituída depois que a candidata fica saudável.
set -euo pipefail

if [[ $# -ne 1 || -z "$1" ]]; then
	echo "Uso: $0 <imagem:tag>" >&2
	exit 64
fi

image="$1"
if [[ "$image" =~ [[:space:]] ]]; then
	echo "ERRO: a referência da imagem não pode conter espaços" >&2
	exit 64
fi

readonly app_name="petclinic-production"
readonly candidate_name="${app_name}-candidate-$$"
readonly host_port="${PETCLINIC_PORT:-8080}"
readonly wait_seconds="${DEPLOY_WAIT_SECONDS:-120}"

if ! [[ "$host_port" =~ ^[1-9][0-9]{0,4}$ ]] || ((host_port > 65535)); then
	echo "ERRO: PETCLINIC_PORT deve ser uma porta entre 1 e 65535" >&2
	exit 64
fi
if ! [[ "$wait_seconds" =~ ^[1-9][0-9]*$ ]]; then
	echo "ERRO: DEPLOY_WAIT_SECONDS deve ser um inteiro positivo" >&2
	exit 64
fi

cleanup_candidate() {
	docker rm -f "$candidate_name" >/dev/null 2>&1 || true
}
trap cleanup_candidate EXIT

wait_for_healthy() {
	local container="$1"
	local deadline=$((SECONDS + wait_seconds))
	local health

	while ((SECONDS < deadline)); do
		health="$(docker inspect --format '{{if .State.Health}}{{.State.Health.Status}}{{else}}none{{end}}' "$container")"
		case "$health" in
		healthy)
			return 0
			;;
		unhealthy|none)
			echo "ERRO: container $container ficou $health" >&2
			docker logs --tail 100 "$container" >&2 || true
			return 1
			;;
		esac
		sleep 2
	done

	echo "ERRO: container $container não ficou saudável em ${wait_seconds}s" >&2
	docker logs --tail 100 "$container" >&2 || true
	return 1
}

previous_image=""
if docker container inspect "$app_name" >/dev/null 2>&1; then
	previous_image="$(docker inspect --format '{{.Config.Image}}' "$app_name")"
fi

echo "Obtendo imagem da release: $image"
docker pull "$image"

echo "Validando a candidata antes de trocar a produção"
docker run -d --name "$candidate_name" "$image" >/dev/null
wait_for_healthy "$candidate_name"
cleanup_candidate
trap - EXIT

echo "Publicando $image na porta $host_port"
docker rm -f "$app_name" >/dev/null 2>&1 || true
if docker run -d --name "$app_name" --restart unless-stopped -p "${host_port}:8080" "$image" >/dev/null && wait_for_healthy "$app_name"; then
	echo "Deploy concluído: $app_name executa $image na porta $host_port"
	exit 0
fi

# Se a troca falhar, restaura automaticamente a release anterior já validada.
docker rm -f "$app_name" >/dev/null 2>&1 || true
if [[ -n "$previous_image" ]]; then
	echo "ERRO: a nova release falhou; restaurando $previous_image" >&2
	docker run -d --name "$app_name" --restart unless-stopped -p "${host_port}:8080" "$previous_image" >/dev/null
	wait_for_healthy "$app_name" || true
fi
exit 1
