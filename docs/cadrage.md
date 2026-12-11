# Note de cadrage
# Passerelle de contrôle pour agents IA

> Projet personnel, non industrialisé.
> Objectif : montrer comment on fait passer
> un agent IA du POC à la production
> dans une banque.


## 1. Le problème

Les banques ont des agents IA en POC.
Ils ne passent pas en production.

Le RSSI, la conformité et le contrôle interne
posent quatre questions sans réponse :

1. Qu'est-ce que l'agent a le droit de faire ?
2. Qui valide quand c'est risqué ?
3. Peut-on reconstituer qui a fait quoi,
   et pourquoi ?
4. Combien ça coûte,
   et peut-on le couper ?

Aujourd'hui, chaque équipe recode
ses garde-fous dans son agent,
chacune à sa façon.


## 2. Le cas d'usage

Contestation d'une opération carte.

Un client signale une opération
qu'il ne reconnaît pas.

La banque doit rembourser
une opération non autorisée
au plus tard à la fin
du jour ouvré suivant
(art. L133-18 du Code monétaire et financier),
sauf soupçon de fraude du client.

L'agent :

1. lit la réclamation ;
2. consulte les transactions du client ;
3. vérifie les règles applicables ;
4. propose une décision :
   rembourser, rejeter,
   ou demander une pièce.


## 3. Les acteurs

- **Client** :
  dépose la réclamation.
- **Agent de contestation** :
  instruit le dossier,
  propose une décision.
- **Passerelle** :
  contrôle chaque appel
  de l'agent vers le SI.
- **Conseiller** :
  valide les actions sensibles.
- **Contrôle interne** :
  relit le journal d'audit.


## 4. Les exigences

### E1 — Droits trop larges (v1)

L'agent n'appelle que les outils autorisés,
limités au dossier en cours.

### E2 — Injection de prompt (v1)

Les limites (plafond, périmètre)
sont appliquées par la passerelle,
jamais par le prompt.

### E3 — Double remboursement (v1)

Toute action d'écriture
porte une clé d'idempotence.

### E4 — Audit (v1)

Journal infalsifiable.
On y garde : la demande, la décision,
la version de la règle et du modèle.
Le dossier est rejouable.

### E5 — Action sensible (v1)

Au-dessus d'un seuil, ou en cas de doute :
validation humaine, avec expiration.

### E6 — Données personnelles (v1, simple)

Numéro de carte et IBAN masqués
avant envoi au modèle.

### E7 — Coût (v1)

Budget par agent,
coupure automatique,
arrêt d'urgence.

### E8 — Régression (v1)

Dossiers de référence
rejoués en CI.

### E9 — Panne du fournisseur LLM (limite)

Le dossier bascule
dans la file des conseillers.
Documenté comme limite, pas codé en v1.

### E10 — Analyse de risques EBIOS RM (v2)

Analyse selon la méthode EBIOS Risk Manager
de l'ANSSI, dans docs/ebios-rm.md,
avec ses 5 ateliers :
socle de sécurité, sources de risque,
scénarios stratégiques, scénarios opérationnels,
traitement du risque.
Chaque mesure retenue est reliée
à une exigence (E1 à E9) ou notée
comme risque résiduel accepté.


## 5. Hors périmètre

- Authentification réelle
  des clients et des conseillers.
- Connexion à un vrai SI bancaire :
  les transactions sont simulées.
- Haute disponibilité de la passerelle.


## 6. Ce qu'on mesurera

- Latence ajoutée par la passerelle
  (p50, p95).
- Nombre d'actions bloquées, par motif.
- Coût en jetons par dossier.
