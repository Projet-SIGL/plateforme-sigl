# Déploiement Azure staging — issue #50 (T04)

## Périmètre exact

À chaque push sur `main`, si la variable repository `AZURE_STAGING_ENABLED` vaut exactement `true`, le workflow `.github/workflows/deploy-staging.yml` : construit quatre images (frontend, API Gateway, Apprentis, Projets), étiquette chacune avec le SHA complet (`github.sha`), les pousse dans ACR par OIDC, met à jour quatre Container Apps **déjà provisionnées**, puis vérifie le frontend HTTPS, la découverte OIDC du realm Keycloak et la santé du gateway. Il n'effectue aucune action tant que le garde-fou vaut absent/`false`.

À la date de préparation, `main` ne contient aucun Dockerfile et ne contient que les trois dossiers services `api-gateway`, `apprentis`, `projets`. Les quatre Dockerfiles et le Compose concernés sont dans la PR #191 (issue #49), actuellement ouverte. Le déploiement reste donc bloqué avant activation jusqu'à la fusion de #191 et aux corrections de revue. Les services `ressources`, `reunions-documents`, `appreciations` et `notifications` ne sont pas présents comme projets conteneurisés livrables dans `main` au moment de la préparation; les routes/valeurs par défaut correspondantes dans la configuration ne constituent pas des images. Ajouter explicitement leur Dockerfile, configuration runtime, image, app et contrôle de santé au workflow quand ils seront livrables; le pipeline ne prétend pas les déployer.

## Déclenchement, identité et permissions

- Déclencheur : `push` vers `main` uniquement. Une PR ne déploie pas avant son merge; chaque commit poussé sur `main` est ciblé.
- Job conditionné par `vars.AZURE_STAGING_ENABLED == 'true'` (variable **repository**, pas variable Environment, nécessaire pour ce `if` de job). Garder absent/`false` jusqu'à la validation opératoire.
- Environment GitHub exact `staging`. La fédération Entra attend `repo:Projet-SIGL/plateforme-sigl:environment:staging`, émetteur `https://token.actions.githubusercontent.com`, audience `api://AzureADTokenExchange`.
- Permissions GitHub strictes : `contents: read`, `id-token: write`; pas d'écriture dépôt. Azure Login `azure/login@v2` par OIDC, aucun mot de passe client GitHub/Azure.
- Concurrence exclusive `azure-staging`; le workflow ne crée/supprime pas d'apps et ne modifie que les quatre images via `az containerapp update`.
- Les runners GitHub hébergés doivent joindre les URLs de santé publiques. Ne rendez pas une API ou une base publique uniquement pour faire passer le smoke test; configurez un runner/probe réseau approuvé ou laissez les apps internes contrôlées par les probes Container Apps.

## Variables GitHub — toutes non secrètes

La plupart sont écrites par `infra/setup-staging-azure.sh` après que l'infrastructure applicative existe. Contrôler **Settings → Secrets and variables → Actions → Variables → Repository variables**. Ne renseigner aucune donnée confidentielle dans les variables de configuration Vite.

| Variable | Contenu / source |
|---|---|
| `AZURE_STAGING_ENABLED` | `false` initialement; passer à `true` uniquement après approbation Azure/GitHub et preuve des prérequis. |
| `AZURE_CLIENT_ID`, `AZURE_TENANT_ID`, `AZURE_SUBSCRIPTION_ID` | IDs non secrets de l'app OIDC Entra, du tenant et de l'abonnement autorisé. |
| `AZURE_RESOURCE_GROUP`, `ACR_NAME` | Groupe de ressources et nom ACR (sans `.azurecr.io`). |
| `STAGING_FRONTEND_APP`, `STAGING_GATEWAY_APP`, `STAGING_APPRENTIS_APP`, `STAGING_PROJETS_APP` | Noms exacts des Container Apps déjà existantes dans ce groupe. |
| `STAGING_FRONTEND_URL`, `STAGING_GATEWAY_HEALTH_URL` | URL HTTPS publiques vérifiées : racine frontend et endpoint gateway `/actuator/health`. |
| `STAGING_KEYCLOAK_URL`, `STAGING_KEYCLOAK_REALM`, `STAGING_KEYCLOAK_CLIENT_ID` | URL publique HTTPS de l'issuer, realm et client public OIDC réellement configurés. |
| `STAGING_API_BASE_URL` | URL HTTPS réellement routable du gateway, avec préfixe API validé (souvent `/api`). Intégrée au bundle Vite; non secrète. |
| `STAGING_EXTRA_HEALTH_URLS` | Facultatif : URLs de santé HTTP HTTPS supplémentaires séparées par virgules, uniquement si `status: UP` est vérifié et accessible depuis le runner. Ne pas y inscrire une app privée. |

Le workflow exige des endpoints de santé répondant JSON avec `
Le workflow exige des endpoints de santé renvoyant un JSON contenant ``status: UP` pour les URL obligatoires. La clé `STAGING_EXTRA_HEALTH_URLS` permet d'ajouter des services si leurs endpoints Actuator existent; d'après la configuration inspectée, le gateway publie `/actuator/health`, Apprentis a une dépendance Actuator sur la tête #191 mais le diagnostic de revue indique que l'API derrière gateway n'est pas configurée pour externaliser chaque service; Projets n'a pas Actuator sur `main` et le ticket #139/PR #140 est ouvert. N'ajoutez pas de fausses URL de santé. Le script d'amorçage ne crée que l'identité OIDC, ACR, espace Container Apps/Log Analytics si absent, rattache les identités de pull, fixe les variables GitHub non secrètes et crée les rôles ci-dessous; il **ne** crée pas les quatre apps, les bases de données, l'instance Keycloak ni leurs secrets/runtime, URLs DNS, certificats ou CORS. Ces choix dépendent des exigences de données et du budget et requièrent une validation humaine.

## Azure Cloud Shell — préparation d’identité/ACR (pas du déploiement applicatif)

Script : `infra/setup-staging-azure.sh`. Il est idempotent quant aux noms/ressources/attributions qu'il gère et ne supprime rien. Lancer avec Azure CLI connecté au bon tenant/subscription et `gh auth login` donnant le droit d'éditer les variables du dépôt. Exécuter uniquement après approbation propriétaire Azure; vérifier chaque ressource existante et coûts dans le portail. Le script demande ces variables shell : `AZURE_SUBSCRIPTION_ID`, `AZURE_RESOURCE_GROUP`, `AZURE_LOCATION`, `ACR_NAME` (5–50 lettres/chiffres disponibles), `CONTAINER_APP_ENVIRONMENT`, quatre noms d'apps Container Apps **existantes**, et `GITHUB_REPOSITORY=Projet-SIGL/plateforme-sigl`. Il crée si absent le resource group, ACR Basic, Log Analytics et l'environnement Container Apps, une app/service principal Entra avec fédération OIDC Environment `staging`, rôle `AcrPush` au scope ACR, `AcrPull` pour chaque app et `Container Apps Contributor` limité aux ressources des quatre apps. À vérifier avec l'administrateur: les rôles intégrés et le scope le plus réduit sont acceptables pour votre tenant et la manière d'authentification ACR de chaque app; permissions Entra de création/rôle sont requises. Le script ne lit/écrit aucun mot de passe applicatif. Il met `AZURE_STAGING_ENABLED=false` et affiche les IDs/subject. Les URL/realm/client/public routes restent à renseigner après configuration sécurisée de Keycloak et du gateway.

Aucun prix n'est présumé. ACR, Container Apps, Log Analytics, egress, bases managées et disponibilité continue peuvent consommer le crédit étudiant; comparer les tarifs/région/SKU dans le portail avant création, activer alertes/plafonds budgétaires et arrêter/supprimer les ressources inutilisées selon la politique d'équipe. Une alerte budgétaire ne garantit pas l'arrêt automatique de la facturation. Le script ne crée pas les bases de prod, Postgres, Cosmos/Mongo, Blob, Service Bus ou Key Vault car ces besoins, volumes de données, résidence, backups et montants ne sont pas déterminés dans ce ticket.

## Données, secrets et publication

La spécification demande Azure et une table de coûts/SKU (PDF pp. 25–26, 38–39), ainsi que secrets via Key Vault/GitHub Secrets/OIDC, HTTPS, CORS, logs/métriques/alertes et procédure de rollback (p.39). Aucune URL ni architecture staging approuvée n'est fournie par les fichiers/extraits consultés; le pipeline utilise des Container Apps existantes et n'invente pas un prix. Les comptes Keycloak, secrets de clients de service, credentials de base, clés de chiffrement et données de personnes restent dans des secrets runtime Key Vault ou équivalent approuvé, jamais en GitHub variables, args Vite, image ou `.env` commité. Utiliser uniquement données synthétiques en staging jusqu'à accord RGPD (minimisation, accès restreint, durée de conservation, suppression, résidence, sauvegardes, journaux sans jetons/mots de passe/notes privées). Pas de mention d'exigence RGPD précise ni de base légale explicite dans le PDF fourni; faire valider par l'équipe/encadrement/DPD avant données réelles.

Configurer Keycloak avec URL issuer stable HTTPS, client frontend **public** Authorization Code + PKCE, redirect URI et Web Origins exacts du frontend; gateway CORS limité à cette origine (pas `*` avec credentials). `STAGING_API_BASE_URL` doit correspondre à la route `/api` et au routage réel. Le frontend utilise ces valeurs au build: elles sont publiques, ne jamais y placer un secret. Les bases et services privés restent sur le réseau interne avec probes Azure/Container Apps; l'action hébergée ne peut pas faire de santé HTTP privée. TLS sur Keycloak, frontend et gateway; ne pas publier directement PostgreSQL ou endpoints internes pour les rendre joignables au runner.

## Mise en service, vérification et retour arrière manuel

1. Fusionner et valider #191 puis ce workflow; créer l'Environment `staging` dans GitHub (le nom est sensible aux caractères), puis laisser la garde désactivée.
2. Propriétaire Azure valide fédération `repo:Projet-SIGL/plateforme-sigl:environment:staging`, rôle ACR push et permissions update sur les quatre apps, pull ACR, Key Vault/runtime, migrations DB, TLS, ingress et CORS.
3. Vérifier manuellement URLs HTTPS, `/.well-known/openid-configuration`, frontend, gateway `/actuator/health`, disponibilité réseau. Renseigner les variables listées, sans secrets. Pas de santé d'un service non implémenté dans `STAGING_EXTRA_HEALTH_URLS`.
4. Avec l'accord d'équipe seulement, changer la variable repository `AZURE_STAGING_ENABLED` à `true`, fusionner un changement normal sur main, vérifier le run GitHub Actions, les tags SHA complets dans ACR, revisions Container Apps, authentification et parcours applicatifs avec données de test.
5. En échec, la séquence stoppe au premier appel en erreur; le déploiement multi-app n'est pas atomique et n'a pas de rollback automatique. Repasser immédiatement `AZURE_STAGING_ENABLED=false`, diagnostiquer logs/événement de révision; faire réappliquer l'image précédente de chaque app concernée (consigner la SHA connue/URI ACR) par l'admin avec la procédure Azure approuvée, puis relancer smoke tests et ouvrir une issue d'incident. Ne pas déduire qu'un échec de smoke-test a restauré les révisions précédentes.

## Limites assumées

Le ticket couvre staging, non le déploiement en production sur release (#100), centralisation des journaux/traces (#99), qualité de CI PR (#48/#130), persistance et création complète de l'environnement. GitHub API au moment de cette préparation rend le dépôt et issues publics lisibles, mais les paramètres privés Azure, environnements/règles GitHub et secrets ne sont pas accessibles en lecture anonyme. Le script exécute des modifications Azure/GitHub et n'a pas été exécuté/testé ici.
`UP` et échoue au premier appel non-2xx/absence de statut. Le test Keycloak valide l’URL de découverte OIDC. Un retour HTTP `UP` n’équivaut pas à un test fonctionnel des parcours ni n’assure que chaque service métier est public/sain.
