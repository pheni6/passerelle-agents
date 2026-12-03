# ADR-002

# Java 21/Spring pour la passerelle,

# Python pour l'agent de démo

* Statut : accepté
* Date : 2026-12-03



## Contexte

Le coeur bancaire tourne souvent sur des mainframe(COBOL). Les couches d'intégration sont en java:c'est là que la passerelle se place.La passerelle devra tourner sur le serveur bancaire ou être sur un serveur conventionnel , mais pouvoir communiquer avec le serveur bancaire.Cette passerelle devra êtrre codée dans un langage compris par le plus de monde possible dans les équipes de la banque. Les agents IA accéder par la psserelle devront pouvoir tourner au même endroit ou sur un autre serveur/conteneur.

## Options étudiées

1. Tout en Python.
2. Tout en Java.
3. Passerelle en Java,
agent en Python.



## Décision

Java pour la passerelle car c'est un langage qui est utilisé par la banque de manière historique et donc facile à maintenir et faire évoluer par les équipes. Python pour les agents car c'est le langage de prédilection de l'IA et toutes les bibliothèques IA ont déjà été éprouvé.

Option1:Les équipes qui exploitent l'intégration sont Java, maintenance plus difficile.

Option2: les bibliothèques IA en java sont moins mûres, l'agent couterait plus cher à écrire. 

## Conséquences

### Positives

Meilleure maintenabilité de la passerelle en java. Codage plus simple en python car toutes les bibliothèques d'accès aux ia existent deja et sont éprouvés.

### Négatives

Deux compétences à garder une python et une java. Deux chaines de build différentes à maintenir. Implémenter en plus un contrat d'échange en MCP entre la passerelle et les agents.



