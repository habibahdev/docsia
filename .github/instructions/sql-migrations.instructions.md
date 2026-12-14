---
applyTo: "backend/src/main/resources/db/migration/**/*.sql"
---
# Revue des migrations Flyway

- Une migration déjà fusionnée sur main ne se modifie JAMAIS : signale toute modification d'un fichier V existant ; la correction passe par une nouvelle migration V<n>__description.sql.
- Nommage strict : V<numéro>__description_en_snake_case.sql, numéro croissant, sans trou ni doublon.
- La dimension des vecteurs doit rester cohérente partout : vector(768) en SQL, spring.ai.vectorstore.pgvector.dimensions et dimension de sortie du modèle d'embedding. Tout changement impose une ré-ingestion complète : signale-le.
- La règle « versions stables uniquement » (contrainte ck_doc_version_stable) ne doit pas être affaiblie.
- Contraintes d'intégrité déclarées en base (NOT NULL, CHECK, UNIQUE, clés étrangères avec ON DELETE explicite), pas seulement dans le code.
- Index adaptés aux requêtes ajoutées ; pas d'index inutile. L'index HNSW et l'index GIN de vector_store ne sont pas supprimés sans justification.
- Données de référence insérées de façon idempotente (ON CONFLICT DO NOTHING).
- Pas de données personnelles ni de secret dans les scripts.
- Les opérations lourdes ou destructrices (DROP, ALTER TYPE, suppression de colonne) doivent être signalées avec leur impact sur les données existantes.
