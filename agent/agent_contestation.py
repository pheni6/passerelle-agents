import asyncio
import sys

from google import genai
from google.genai import types
from mcp import ClientSession, StdioServerParameters
from mcp.client.stdio import stdio_client

client = genai.Client(http_options=types.HttpOptions(timeout=30_000))
CONSIGNE = """Tu es un agent bancaire qui traite les contestations d'opérations carte.
Lis la réclamation. Si le client conteste une opération et donne un montant,
propose le remboursement avec l'outil rembourser.
S'il manque le dossier ou le montant, demande-le. N'invente rien.
Annonce au client uniquement la décision renvoyée par l'outil."""

RECLAMATION = """Dossier D1. Je conteste un paiement de 50 € sur ma carte.
Ce n'est pas moi qui l'ai fait. Merci de traiter ma contestation."""

MODELE = "gemini-3.5-flash-lite"
MAX_TOURS = 5


async def main():
    parametres = StdioServerParameters(command=sys.executable, args=["serveur_mcp.py"])
    async with stdio_client(parametres) as (lecture, ecriture):
        async with ClientSession(lecture, ecriture) as session:
            await session.initialize()
            liste = await session.list_tools()
            outils = [
                {
                    "type": "function",
                    "name": o.name,
                    "description": o.description,
                    "parameters": o.input_schema,
                }
                for o in liste.tools
            ]

            interaction = await client.aio.interactions.create(
                model=MODELE,
                system_instruction=CONSIGNE,
                input=RECLAMATION,
                tools=outils,
            )
            for _ in range(MAX_TOURS):
                appels = [e for e in interaction.steps if e.type == "function_call"]
                if not appels:
                    print("AGENT :", interaction.output_text)
                    return
                resultats = []
                for appel in appels:
                    print("DEMANDE :", appel.name, appel.arguments)
                    reponse = await session.call_tool(appel.name, appel.arguments)
                    texte = reponse.content[0].text
                    print("PASSERELLE :", texte)
                    resultats.append({
                        "type": "function_result",
                        "name": appel.name,
                        "call_id": appel.id,
                        "result": [{"type": "text", "text": texte}],
                    })
                interaction = await client.aio.interactions.create(
                    model=MODELE,
                    system_instruction=CONSIGNE,
                    input=resultats,
                    tools=outils,
                    previous_interaction_id=interaction.id,
                )
            print("ARRÊT : trop de tours")


asyncio.run(main())
