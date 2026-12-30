"""Appelle l'outil MCP « rembourser » sans modèle d'IA, pour le tester à la main.

Usage : python essayer.py D1 50.00 "carte volée"
"""
import asyncio
import sys
from pathlib import Path

from mcp import ClientSession, StdioServerParameters
from mcp.client.stdio import stdio_client

SERVEUR = Path(__file__).with_name("serveur_mcp.py")


async def main(dossier: str, montant: str, commentaire: str="") -> None:
    parametres = StdioServerParameters(command=sys.executable, args=[str(SERVEUR)])
    async with stdio_client(parametres) as (lecture, ecriture):
        async with ClientSession(lecture, ecriture) as session:
            await session.initialize()
            resultat = await session.call_tool(
                "rembourser",
                {"dossierDemande": dossier, "montant": montant, "commentaire": commentaire},
            )
            print("ERREUR" if resultat.is_error else "OK")
            for bloc in resultat.content:
                print(bloc.text)


if __name__ == "__main__":
    if len(sys.argv) not in (3,4):
        sys.exit(__doc__)
    asyncio.run(main(*sys.argv[1:]))
