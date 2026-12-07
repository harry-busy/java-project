# Read the root .env as literal data, never execute it as a shell script.
if [ -f .env ]; then
  while IFS= read -r configuration_line || [ -n "$configuration_line" ]; do
    configuration_line=$(printf '%s' "$configuration_line" | tr -d '\r')
    case "$configuration_line" in ''|\#*) continue ;; esac
    case "$configuration_line" in *=*) ;; *) echo 'Invalid .env: use NAME=value' >&2; exit 1 ;; esac
    configuration_key=${configuration_line%%=*}
    configuration_value=${configuration_line#*=}
    case "$configuration_key" in *[!A-Za-z0-9_]*|[0-9]*|'') echo 'Invalid .env variable name' >&2; exit 1 ;; esac
    case "$configuration_value" in \"*\") configuration_value=${configuration_value#\"}; configuration_value=${configuration_value%\"} ;; \'*\') configuration_value=${configuration_value#\'}; configuration_value=${configuration_value%\'} ;; esac
    # Respect explicit environment values supplied by the operator or host.
    if ! printenv "$configuration_key" >/dev/null 2>&1; then
      export "$configuration_key=$configuration_value"
    fi
  done < .env
fi
