#!/usr/bin/env bash
# Bootstrap Azure identity and registry/environment for issue #50.
# Run in Azure Cloud Shell (Bash) after four approved Container Apps already exist.
set -euo pipefail

required=(AZURE_SUBSCRIPTION_ID AZURE_RESOURCE_GROUP AZURE_LOCATION ACR_NAME CONTAINER_APP_ENVIRONMENT STAGING_FRONTEND_APP STAGING_GATEWAY_APP STAGING_APPRENTIS_APP STAGING_PROJETS_APP GITHUB_REPOSITORY)
for name in "${required[@]}"; do
  if [[ -z "${!name:-}" ]]; then echo "ERROR: export $name before running this script" >&2; exit 2; fi
done
[[ "$GITHUB_REPOSITORY" == "Projet-SIGL/plateforme-sigl" ]] || { echo 'ERROR: GITHUB_REPOSITORY must be Projet-SIGL/plateforme-sigl' >&2; exit 2; }
[[ "$ACR_NAME" =~ ^[a-zA-Z0-9]{5,50}$ ]] || { echo 'ERROR: ACR_NAME must be 5-50 alphanumeric characters' >&2; exit 2; }
for tool in az gh; do command -v "$tool" >/dev/null || { echo "ERROR: $tool CLI is required; start Cloud Shell with Bash and authenticate." >&2; exit 2; }; done
az account set --subscription "$AZURE_SUBSCRIPTION_ID"
SUBSCRIPTION_ID="$(az account show --query id -o tsv)"
TENANT_ID="$(az account show --query tenantId -o tsv)"
RG_ID="$(az group create --name "$AZURE_RESOURCE_GROUP" --location "$AZURE_LOCATION" --query id -o tsv)"
# Existing resources are reused; no delete/replace operation is used.
az acr show --name "$ACR_NAME" --resource-group "$AZURE_RESOURCE_GROUP" >/dev/null 2>&1 || \
  az acr create --name "$ACR_NAME" --resource-group "$AZURE_RESOURCE_GROUP" --location "$AZURE_LOCATION" --sku Basic --admin-enabled false >/dev/null
ACR_ID="$(az acr show --name "$ACR_NAME" --resource-group "$AZURE_RESOURCE_GROUP" --query id -o tsv)"
# Container Apps environment is a shared resource, distinct from application workloads.
if ! az containerapp env show --name "$CONTAINER_APP_ENVIRONMENT" --resource-group "$AZURE_RESOURCE_GROUP" >/dev/null 2>&1; then
  LAW_NAME="${AZURE_RESOURCE_GROUP}-logs"
  az monitor log-analytics workspace show --workspace-name "$LAW_NAME" --resource-group "$AZURE_RESOURCE_GROUP" >/dev/null 2>&1 || \
    az monitor log-analytics workspace create --workspace-name "$LAW_NAME" --resource-group "$AZURE_RESOURCE_GROUP" --location "$AZURE_LOCATION" >/dev/null
  LAW_ID="$(az monitor log-analytics workspace show --workspace-name "$LAW_NAME" --resource-group "$AZURE_RESOURCE_GROUP" --query customerId -o tsv)"
  LAW_KEY="$(az monitor log-analytics workspace get-shared-keys --workspace-name "$LAW_NAME" --resource-group "$AZURE_RESOURCE_GROUP" --query primarySharedKey -o tsv)"
  az containerapp env create --name "$CONTAINER_APP_ENVIRONMENT" --resource-group "$AZURE_RESOURCE_GROUP" --location "$AZURE_LOCATION" --logs-workspace-id "$LAW_ID" --logs-workspace-key "$LAW_KEY" >/dev/null
  unset LAW_KEY
fi
ENV_ID="$(az containerapp env show --name "$CONTAINER_APP_ENVIRONMENT" --resource-group "$AZURE_RESOURCE_GROUP" --query id -o tsv)"
# The user-assigned Entra application enables OIDC for the named GitHub Environment.
APP_NAME="sigl-staging-github-actions"
APP_ID="$(az ad app list --display-name "$APP_NAME" --query '[0].appId' -o tsv)"
if [[ -z "$APP_ID" || "$APP_ID" == None ]]; then APP_ID="$(az ad app create --display-name "$APP_NAME" --query appId -o tsv)"; fi
OBJECT_ID="$(az ad app show --id "$APP_ID" --query id -o tsv)"
SP_ID="$(az ad sp list --filter "appId eq '$APP_ID'" --query '[0].id' -o tsv)"
if [[ -z "$SP_ID" || "$SP_ID" == None ]]; then SP_ID="$(az ad sp create --id "$APP_ID" --query id -o tsv)"; fi
SUBJECT="repo:${GITHUB_REPOSITORY}:environment:staging"
FED_NAME="github-staging-environment"
if ! az ad app federated-credential list --id "$APP_ID" --query "[?name=='$FED_NAME']|[0].name" -o tsv | grep -qx "$FED_NAME"; then
  az ad app federated-credential create --id "$APP_ID" --parameters "{\"name\":\"$FED_NAME\",\"issuer\":\"https://token.actions.githubusercontent.com\",\"subject\":\"$SUBJECT\",\"description\":\"GitHub Actions staging deployment\",\"audiences\":[\"api://AzureADTokenExchange\"]}" >/dev/null
fi
# ACR push scope only on the registry; runtime pull is assigned separately to each app identity.
if ! az role assignment list --assignee "$SP_ID" --scope "$ACR_ID" --query "[?roleDefinitionName=='AcrPush']|[0].id" -o tsv | grep -q .; then
  az role assignment create --assignee-object-id "$SP_ID" --assignee-principal-type ServicePrincipal --role AcrPush --scope "$ACR_ID" >/dev/null
fi
APPS=("$STAGING_FRONTEND_APP" "$STAGING_GATEWAY_APP" "$STAGING_APPRENTIS_APP" "$STAGING_PROJETS_APP")
for app in "${APPS[@]}"; do
  APP_RESOURCE_ID="$(az containerapp show --name "$app" --resource-group "$AZURE_RESOURCE_GROUP" --query id -o tsv)" || { echo "ERROR: Container App $app must already exist. No workload app is created by this bootstrap." >&2; exit 3; }
  APP_ENV_ID="$(az containerapp show --name "$app" --resource-group "$AZURE_RESOURCE_GROUP" --query properties.environmentId -o tsv)"
  [[ "${APP_ENV_ID,,}" == "${ENV_ID,,}" ]] || { echo "ERROR: $app is not in $CONTAINER_APP_ENVIRONMENT" >&2; exit 3; }
  az containerapp identity assign --name "$app" --resource-group "$AZURE_RESOURCE_GROUP" --system-assigned >/dev/null
  PRINCIPAL_ID="$(az containerapp show --name "$app" --resource-group "$AZURE_RESOURCE_GROUP" --query identity.principalId -o tsv)"
  if ! az role assignment list --assignee "$PRINCIPAL_ID" --scope "$ACR_ID" --query "[?roleDefinitionName=='AcrPull']|[0].id" -o tsv | grep -q .; then
    az role assignment create --assignee-object-id "$PRINCIPAL_ID" --assignee-principal-type ServicePrincipal --role AcrPull --scope "$ACR_ID" >/dev/null
  fi
  az containerapp registry set --name "$app" --resource-group "$AZURE_RESOURCE_GROUP" --server "${ACR_NAME}.azurecr.io" --identity system >/dev/null
  # Grant update permission on this app resource only (not the whole subscription/RG).
  if ! az role assignment list --assignee "$SP_ID" --scope "$APP_RESOURCE_ID" --query "[?roleDefinitionName=='Container Apps Contributor']|[0].id" -o tsv | grep -q .; then
    az role assignment create --assignee-object-id "$SP_ID" --assignee-principal-type ServicePrincipal --role 'Container Apps Contributor' --scope "$APP_RESOURCE_ID" >/dev/null
  fi
done
# Set only non-secret repository variables. Keep the safety gate disabled.
gh auth status >/dev/null
gh variable set AZURE_STAGING_ENABLED --repo "$GITHUB_REPOSITORY" --body false
gh variable set AZURE_CLIENT_ID --repo "$GITHUB_REPOSITORY" --body "$APP_ID"
gh variable set AZURE_TENANT_ID --repo "$GITHUB_REPOSITORY" --body "$TENANT_ID"
gh variable set AZURE_SUBSCRIPTION_ID --repo "$GITHUB_REPOSITORY" --body "$SUBSCRIPTION_ID"
gh variable set AZURE_RESOURCE_GROUP --repo "$GITHUB_REPOSITORY" --body "$AZURE_RESOURCE_GROUP"
gh variable set ACR_NAME --repo "$GITHUB_REPOSITORY" --body "$ACR_NAME"
gh variable set STAGING_FRONTEND_APP --repo "$GITHUB_REPOSITORY" --body "$STAGING_FRONTEND_APP"
gh variable set STAGING_GATEWAY_APP --repo "$GITHUB_REPOSITORY" --body "$STAGING_GATEWAY_APP"
gh variable set STAGING_APPRENTIS_APP --repo "$GITHUB_REPOSITORY" --body "$STAGING_APPRENTIS_APP"
gh variable set STAGING_PROJETS_APP --repo "$GITHUB_REPOSITORY" --body "$STAGING_PROJETS_APP"
printf '\nBootstrap complete. GitHub repository variables set; AZURE_STAGING_ENABLED=false.\n'
printf 'OIDC subject: %s\nTenant ID: %s\nClient ID: %s\nSubscription ID: %s\nResource group: %s\nACR login server: %s.azurecr.io\nContainer Apps environment: %s\n' "$SUBJECT" "$TENANT_ID" "$APP_ID" "$SUBSCRIPTION_ID" "$AZURE_RESOURCE_GROUP" "$ACR_NAME" "$CONTAINER_APP_ENVIRONMENT"
printf 'Now set the HTTPS URLs and OIDC client settings in the deployment guide; review app runtime/secrets/network before enabling deployment.\n'
