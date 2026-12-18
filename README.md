# Passerelle de contrôle pour agents IA

Un agent IA qui agit dans un SI bancaire doit être contrôlé
par autre chose que son prompt. Cette passerelle se place entre
l'agent et le SI : chaque appel de l'agent passe par elle, et
c'est elle qui décide s'il est exécuté, bloqué ou mis en attente
d'une validation humaine.

Cas d'usage : la contestation d'une opération carte. L'agent
instruit le dossier et propose un remboursement ; la passerelle
vérifie qu'il en a le droit.

Projet personnel, non industrialisé : les transactions et le SI
sont simulés.

## Ce que fait la passerelle

| Exigence | Ce qui est contrôlé |
|---|---|
| E1 Droits | l'agent n'appelle que les outils autorisés, sur le dossier en cours |
| E2 Limites | plafond appliqué par la passerelle, jamais par le prompt (configurable) |
| E3 Idempotence | une clé par action d'écriture : jamais deux remboursements |
| E4 Audit | journal chaîné par SHA-256 : une ligne modifiée casse la chaîne |
| E5 Validation humaine | au-dessus d'un seuil, un conseiller valide ou refuse, avec expiration |
| E6 Données personnelles | numéro de carte et IBAN masqués avant d'écrire au journal |
| E7 Budget | un budget par agent : au-delà, refus (429) puis agent coupé ; arrêt d'urgence global (503), déclenché et levé par une route d'administration journalisée |
| E8 Régression | 11 dossiers de référence (cas limites 100,00 / 100,01 / 150,00 / 150,01, droits, clé absente, doute) rejoués à chaque push par GitHub Actions |

Limite de la v1 : les routes `/admin/*` ne sont pas protégées.
En production, elles demanderaient une authentification forte et un
rôle distinct de celui des agents.

Limite vue grâce au banc de régression, puis corrigée dans la réponse :
à 120 € avec un commentaire suspect, on ne voyait que SEUIL. Le champ
`motifs` donne maintenant la liste complète ; `motif` ne change pas, pour
ne pas casser ceux qui le lisent. Le journal d'audit ne note encore que
le premier motif.

Ensuite : E10 (analyse de risques EBIOS RM, voir la note de cadrage).

## Stack

Java 21, Spring Boot 4, Maven. 149 tests, écrits en TDD, dont les dossiers de référence
(`src/test/resources/regression/dossiers.csv`).

## Lancer

```bash
cd passerelle
./mvnw test             # la suite complète
./mvnw spring-boot:run  # la passerelle sur le port 8080
```

Exemple d'appel :

```bash
curl -X POST localhost:8080/outils/rembourser \
  -H "Content-Type: application/json" \
  -H "Idempotency-Key: 42" \
  -d '{"agent":"agent-contestation","dossierEnCours":"D1","dossierDemande":"D1","montant":120.00,"commentaire":"","versionModele":"v1"}'
```

Autres points d'entrée : `GET /audit`,
`POST /validations/{id}/valider`, `POST /validations/{id}/refuser`,
`POST` et `DELETE /admin/arret-urgence`, `POST /admin/agents/{agent}/retablir`.

Réglages (`application.properties`) : `passerelle.plafond`,
`passerelle.seuil-validation`, `passerelle.validation.delai`,
`passerelle.budget-agent`, `passerelle.cout-appel`.

## Documentation

- [Note de cadrage](docs/cadrage.md) : le problème, les acteurs, les exigences.
- [ADR-001](docs/adr/0001-passerelle-centrale.md) : une passerelle centrale
  plutôt que des garde-fous dans chaque agent.
- [ADR-002](docs/adr/0002-langages.md) : Java 21 / Spring pour la passerelle,
  Python pour l'agent de démonstration.
