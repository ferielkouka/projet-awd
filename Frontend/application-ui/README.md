# StudHire — interface des candidatures (React)

Front React (Vite) du microservice **application-service** : l'étudiant parcourt les offres, postule avec un de ses CV, suit ses candidatures (historique, entretien) et peut se retirer ; le recruteur traite les candidatures de ses offres et prend des notes internes.

- 🇫🇷 / 🇬🇧 : bouton de langue en haut (choix mémorisé)
- ☀️ / 🌙 : thème clair, sombre ou système (choix mémorisé)
- Responsive : mobile d'abord (maquette "Job finder"), grille sur grand écran
- Erreurs du backend (Problem Details) affichées telles quelles : 409 doublon, 503 service indisponible…

## Lancer

```bash
cd Frontend/application-ui
npm install
npm run dev          # http://localhost:5173
```

Le front appelle toujours `/api/...` ; Vite redirige vers la Gateway si `GATEWAY_URL` est renseigné dans `.env`, sinon directement vers `application-service` (8085), `offer-service` (8084), `cv-service` (8082) et `interview-service` (8086). Il faut donc que ces services tournent.

## Deux modes de connexion (`.env`)

| `VITE_AUTH_MODE` | Utilisation |
|---|---|
| `demo` (défaut) | Sans Keycloak : profils Étudiant (id du CV-service, ex. `4`), Recruteur (id entreprise, ex. `1`), Admin. Le backend doit tourner avec `SECURITY_ENABLED=false`. |
| `keycloak` | Connexion Keycloak (realm `studhire`, client `studhire-frontend`, fichier `Backend/application-service/keycloak/studhire-realm.json`). Comptes : `ines/ines123`, `recruteur/recruteur123`, `admin/admin123`. |

## Écrans

| Rôle | Écrans |
|---|---|
| Étudiant | Offres (recherche, filtre Stage/Emploi, favoris) · Détail d'une offre (accordéons, bouton Postuler) · Postuler (choix du CV, lettre) · Mes candidatures (filtres, historique, entretien, retrait avec raison) · Favoris · Profil |
| Recruteur | Offres de l'entreprise · Candidatures d'une offre (statistiques, Étudier / Accepter / Refuser) · Notes internes |
| Étudiant & Recruteur | Entretiens (interview-service) : étudiant = ses entretiens + feedback reçu ; recruteur = planifier depuis une candidature acceptée, marquer réalisé / annuler, supprimer, donner un feedback (note 1-5, décision) |
| Tous | Profil : langue, thème, déconnexion |

## Structure

```
src/
├── api/          client HTTP (token ou en-têtes de démo), appels des 3 services
├── auth/         Keycloak (keycloak-js) ou mode démo
├── i18n/         textes FR / EN
├── theme/        clair / sombre / système
├── components/   barre du haut, navigation flottante, cartes, modale, badges, frise
└── pages/        Connexion, Offres, Détail, Postuler, Mes candidatures, Favoris, Recrutement, Profil
```
