"""Features públicas/minimizadas para a classificação experimental do ElderConnect.

Não utiliza ID do usuário, nome, e-mail, idade nem coordenadas precisas.
"""
from math import log1p

FEATURE_NAMES = [
    "interesse_compativel", "mesma_cidade", "gratuito",
    "log_preco", "distancia_conhecida", "distancia_km_normalizada",
]


def make_features(interests, city, event):
    category = str(event.get("categoryId", "")).casefold().strip()
    interested = {str(i).casefold().strip() for i in (interests or [])}
    same_city = bool(city and event.get("city") and
                     str(city).casefold().strip() == str(event["city"]).casefold().strip())
    price = max(0.0, float(event.get("price", 0) or 0))
    distance = event.get("distanceKm")
    distance_known = distance is not None
    return [
        float(category in interested),
        float(same_city),
        float(price == 0),
        min(log1p(price) / 6.0, 2.5),
        float(distance_known),
        min(max(float(distance), 0) / 100.0, 3.0) if distance_known else 0.0,
    ]
