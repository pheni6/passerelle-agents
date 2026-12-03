# ADR-001

# Une passerelle centrale plutôt que

# des garde-fous dans chaque agent

* Statut : accepté
* Date : 2026-12-02



## Contexte

La banque doit analyser chaque paiement et rembourser le client.

* chaque équipe écrit ses propres gardes fous
* personne ne peut prouver au RSSI que tous les agents respectent les mêmes règles
* rien ne passe en production



## Options étudiées

1. Garde-fous codés dans chaque agent.
2. Passerelle centrale
entre les agents et le SI.
3. Ce que proposent les clouds comme Azure ... avec des gardes fous existants mais il faut vérifier que ces gardes fous correspondent bien aux règles bancaires.





## Décision

Je choisis la passerelle, cela rendra plus de cohérence à l'ensemble du processus, permettra de règler les problèmes en un seul endroit, plutôt que de devoir modifier pour chaque agent, et respectera la sécurité au niveau bancaire.

il est également possible d'associer a un cloud et de garder leurs guard rails tout en ayant les règles métier dans notre passerelle. Le filtre du cloud servira de protection supplémentaire. Les agents n'ont aucun accès direct au SI: seule la passerelle détient les accès.

Option1: chaque équipes a ses propres règles, donc rien de prouvable devant le RSSI.

Option3: les garde-fous du cloud sont génériques. Ils ne connaissent pas les règles bancaires (par exemple, remboursement à J+1 ouvré).

## Conséquences

### Positives

Un seul endroit à changer pour les règles. une tracabilité mieux maitrisée

* les équipes se concentrent désormais sur les règles métiers Les règles communes(droits,audit,validation) sont au même endroit.

### Négatives

peut devenir un goulet d'étranglement notamment en terme de performance.

* Devra peut être contenir un mix de règles complexes provenant des différents services , donc nécessite un travail de réunion et coordination entre services.
* Nécessitera donc un accord de toutes les parties prenantes.
* Nécessitera beaucoup de tests pour s'assurer de sa fiabilité, tests multi services.
* La passerelle pourrait devenir un single point of failure donc nécessitera un cluster avec load balancing pour assurer le service

