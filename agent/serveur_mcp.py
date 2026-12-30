from mcp.server.mcpserver import MCPServer
from decimal import Decimal
import httpx
NOM_OUTIL="rembourser"
mcp = MCPServer("passerelle")
AGENT="agent-contestation"
DOSSIER_EN_COURS="D1"
VERSION_MODELE="1.0"
@mcp.tool()
def rembourser(dossierDemande: str,montant:Decimal,commentaire:str="") -> str:
        """Propose le remboursement d'une opération contestée.

        dossierDemande : identifiant du dossier à rembourser.
        montant : montant en euros.
        commentaire : à remplir seulement si l'agent a un doute sur le dossier, sinon laisser vide.

        La passerelle décide : AUTORISE, EN_ATTENTE ou REFUSE.
        """
        serveur="http://localhost:8080/outils/"+NOM_OUTIL
        headers={"Content-Type":"application/json","Idempotency-Key":str(NOM_OUTIL+"_"+dossierDemande)}
        json={"agent":AGENT, "dossierEnCours":DOSSIER_EN_COURS,"dossierDemande":dossierDemande ,"montant":str(montant), "commentaire":commentaire,"versionModele":VERSION_MODELE }
        reponse=httpx.post(serveur,headers=headers,json=json)
        return reponse.text


if __name__ == "__main__":
    mcp.run()