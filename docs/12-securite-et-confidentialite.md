# 12 — Sécurité et confidentialité

DocsIA est public et anonyme : la sécurité repose sur la **limitation des abus**, la **validation systématique** et la **minimisation des données**.

## 1. Modèle de menaces

| # | Menace | Impact | Mesures |
|---|---|---|---|
| M1 | Abus / épuisement du quota Gemini (coût) | Indisponibilité, facture | Rate limiting par IP, taille de question plafonnée, budget de contexte, quota/plafond de dépense côté Google, métriques et alertes |
| M2 | Injection de prompt via la question | Réponses détournées, fuite des consignes | Consignes défensives, délimiteurs, périmètre strict, tests d'injection dans le golden set |
| M3 | Injection de prompt via une page de documentation | Idem | Sources en liste blanche, contexte traité comme donnée, relecture des anomalies d'ingestion |
| M4 | XSS via le Markdown généré | Vol de session/données côté navigateur | Assainissement du rendu Markdown, interdiction du HTML brut, CSP stricte ; Angular assainit par défaut, ne jamais utiliser `bypassSecurityTrust*` sur du contenu généré |
| M5 | SSRF via le crawler | Accès à des ressources internes | Liste blanche de domaines, refus des IP privées/loopback, pas de redirection hors liste |
| M6 | Devinette/vol d'un `conversationId` | Lecture d'une conversation | UUID v4 aléatoire, jamais dans des logs d'accès (`POST` + corps), expiration |
| M7 | Accès non autorisé à l'administration | Ingestion malveillante, coût | Clé d'API, désactivée par défaut, non exposée publiquement, comparaison à temps constant |
| M8 | Fuite de secrets (clé Gemini, mots de passe) | Compromission | Variables d'environnement, `.env` ignoré, secrets GitHub, scan de secrets en CI |
| M9 | Dépendances vulnérables | Compromission | Dependabot, scan d'images (analyse statique CodeQL envisagée plus tard) |
| M10 | Déni de service applicatif | Indisponibilité | Rate limiting, timeouts, limites de taille de requête, threads virtuels, limites de ressources des conteneurs |
| M11 | Injection SQL | Compromission des données | Requêtes paramétrées (JPA / filtres Spring AI), jamais de concaténation |
| M12 | Divulgation d'informations techniques | Reconnaissance | `ProblemDetail` génériques en 500, pas de stack trace, Actuator restreint |

## 2. Mesures applicatives

- **Validation** : Bean Validation sur tous les DTO ; rejet des champs inconnus ; plafonds (`question` ≤ 1000 caractères, corps de requête ≤ 16 Ko).
- **CORS** : origines explicites en production, jamais `*`.
- **En-têtes** : `Content-Security-Policy`, `X-Content-Type-Options: nosniff`, `Referrer-Policy`, HSTS au niveau du reverse proxy.
- **Actuator** : seuls `health` (détails masqués) et, si besoin, `metrics`/`prometheus` derrière le réseau interne.
- **Rate limiting** : détails dans [04](04-api.md) §7 et [ADR-012](11-decisions-techniques.md). Derrière un proxy, lire l'IP cliente uniquement depuis un en-tête de proxy de confiance.
- **Conteneurs** : utilisateur non-root, images à version figée, base non exposée publiquement en production.
- **Crawler** : `User-Agent` identifiable, respect de `robots.txt`, domaines autorisés, plafond de taille de page, pas de rendu JavaScript tiers.

## 3. Confidentialité et RGPD

### Données traitées
| Donnée | Finalité | Conservation |
|---|---|---|
| Questions et réponses de la conversation | Assurer le contexte des échanges | 30 jours après la dernière activité, suppression immédiate à la demande du visiteur |
| `conversationId` | Retrouver sa conversation | Identique, stocké côté navigateur |
| Adresse IP | Limitation des abus | **En mémoire uniquement**, non journalisée en base ; durée de la fenêtre de limitation |
| Journaux techniques | Diagnostic | 14 jours ; sans contenu des questions en production |

### Principes
- **Aucun compte, aucun cookie de suivi, aucun outil d'analyse tiers** (sauf décision ultérieure documentée).
- **Minimisation** : on ne demande ni nom, ni e-mail ; la zone de saisie invite à ne pas saisir de données personnelles ou confidentielles.
- **Sous-traitant** : les questions et extraits sont envoyés à **Google (API Gemini)** pour la génération ; une mention claire est affichée dans l'interface et le README. Vérifier les conditions de traitement des données de l'offre Gemini utilisée (usage des données pour l'entraînement notamment) avant la mise en production.
- **Droits** : suppression de la conversation par le visiteur ; pas de réidentification possible sans l'UUID.
- **Base légale envisagée** : intérêt légitime (fonctionnement du service) ; à confirmer lors de la mise en production publique, avec une page « Confidentialité » et des mentions légales.

## 4. Journalisation

- Interdits dans les logs : clé API, `X-Admin-Key`, contenu des questions/réponses en production, `conversationId` complet (le tronquer ou le hacher).
- Autorisés : `requestId`, route, statut, durées, taille des extraits, identifiants techniques de jobs.
- En `dev` uniquement, un niveau `DEBUG` peut afficher prompts et extraits.

## 5. Gestion des secrets

| Secret | Où | Rotation |
|---|---|---|
| `GEMINI_API_KEY` | Variable d'environnement / secrets de l'hébergeur / GitHub Secrets | À la moindre suspicion de fuite ; clé distincte par environnement |
| `DB_PASSWORD` | Idem | À chaque changement d'équipe/hébergement |
| `DOCSIA_ADMIN_KEY` | Idem | Régulière, valeur longue et aléatoire |

Si une clé est commitée par erreur : la **révoquer immédiatement**, puis nettoyer l'historique ; supprimer le fichier ne suffit pas.

## 6. Checklist de revue sécurité (avant chaque release)

- [ ] Aucune nouvelle route publique sans validation ni limitation
- [ ] Aucun secret/PII dans les logs ou le dépôt
- [ ] Dépendances à jour, alertes Dependabot/CodeQL traitées
- [ ] Jeu d'évaluation : tentatives d'injection toujours refusées
- [ ] Rendu Markdown assaini, CSP active
- [ ] `/admin` inaccessible depuis l'extérieur
- [ ] Mention Gemini et politique de confidentialité à jour
