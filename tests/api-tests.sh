#!/usr/bin/env bash
# ============================================================
# Tests d'intégration de l'API REST UniShop v2 (Tomcat + MySQL réels).
# Usage : ./tests/api-tests.sh [http://localhost:8080/UniShop/api]
# Chaque test vérifie le code HTTP et un extrait du corps JSON.
# ============================================================
API="${1:-http://localhost:8080/UniShop/api}"
PASS=0; FAIL=0
J='Content-Type: application/json'

check() { # check <libellé> <code attendu> <motif attendu dans le corps> <méthode> <chemin> [corps]
  local label="$1" want="$2" pattern="$3" method="$4" path="$5" data="${6:-}"
  local out code body
  if [ -n "$data" ]; then out=$(curl -s -w '\n%{http_code}' -X "$method" -H "$J" -d "$data" "$API$path")
  else out=$(curl -s -w '\n%{http_code}' -X "$method" "$API$path"); fi
  code=$(tail -n1 <<<"$out"); body=$(sed '$d' <<<"$out")
  if [ "$code" = "$want" ] && grep -q -- "$pattern" <<<"$body"; then
    PASS=$((PASS+1)); printf '\033[32m[OK]\033[0m  %-58s %s %s -> %s\n' "$label" "$method" "$path" "$code"
  else
    FAIL=$((FAIL+1)); printf '\033[31m[KO]\033[0m  %-58s %s %s -> %s (attendu %s)\n      %s\n' "$label" "$method" "$path" "$code" "$want" "${body:0:300}"
  fi
  LAST_BODY="$body"
}

echo "API : $API"
echo "--- Produits"
check "Sonde de santé" 200 '"status":"UP"' GET /health
check "Lister le catalogue" 200 '"nom":"Casque audio"' GET /produits
check "Rechercher par catégorie" 200 '"categorie":"Accessoires"' GET "/produits?q=Accessoires"
check "Détail d'un produit (UTF-8)" 200 'études et le développement' GET /produits/1
check "Produit inexistant -> 404 JSON" 404 '"code":"RESSOURCE_INTROUVABLE"' GET /produits/999
check "Route invalide -> 404 JSON" 404 '"code":"HTTP_404"' GET /produits/abc
check "Disponibilité (3 unités)" 200 '"disponible":true' GET "/produits/1/disponibilite?quantite=3"
check "Disponibilité (1000 unités)" 200 '"disponible":false' GET "/produits/1/disponibilite?quantite=1000"
check "Créer un produit -> 201" 201 '"nom":"Webcam HD"' POST /produits '{"nom":"Webcam HD","description":"Webcam 1080p","prix":89.90,"categorie":"Accessoires","stock":15}'
NEW_ID=$(grep -o '"id":[0-9]*' <<<"$LAST_BODY" | head -1 | cut -d: -f2)
check "Modifier le produit créé" 200 '"stock":20' PUT "/produits/$NEW_ID" '{"nom":"Webcam HD","description":"Webcam 1080p USB-C","prix":89.90,"categorie":"Accessoires","stock":20}'
check "Produit invalide -> 400" 400 '"code":"VALIDATION"' POST /produits '{"nom":"","prix":-5,"categorie":"X","stock":1}'
check "JSON malformé -> 400" 400 '"code":"JSON_INVALIDE"' POST /produits '{"nom": '
check "Méthode non autorisée -> 405" 405 '"code":"HTTP_405"' DELETE /produits/1

echo "--- Commandes"
check "Commande multi-lignes -> 201" 201 '"statut":"EN_ATTENTE"' POST /commandes '{"client":{"nom":"Amira Ben Salah","email":"amira@insat.tn"},"lignes":[{"produitId":2,"quantite":2},{"produitId":3,"quantite":1}]}'
CMD=$(grep -o '"id":[0-9]*' <<<"$LAST_BODY" | head -1 | cut -d: -f2)
grep -q '"montantTotal":168.8' <<<"$LAST_BODY" && echo "      total calculé : 2 x 49.90 + 69.00 = 168.80"
check "Stock décrémenté (40 -> 38)" 200 '"stock":38' GET /produits/2
check "Détail de la commande" 200 '"email":"amira@insat.tn"' GET "/commandes/$CMD"
check "Lister les commandes" 200 "\"id\":$CMD" GET /commandes
check "Stock insuffisant -> 409" 409 '"code":"STOCK_INSUFFISANT"' POST /commandes '{"client":{"nom":"Test","email":"t@insat.tn"},"lignes":[{"produitId":1,"quantite":999}]}'
check "E-mail invalide -> 400" 400 '"code":"VALIDATION"' POST /commandes '{"client":{"nom":"Test","email":"pas-un-email"},"lignes":[{"produitId":1,"quantite":1}]}'
check "Produit inconnu -> 404" 404 '"code":"RESSOURCE_INTROUVABLE"' POST /commandes '{"client":{"nom":"Test","email":"t@insat.tn"},"lignes":[{"produitId":999,"quantite":1}]}'
check "Valider la commande" 200 '"statut":"VALIDEE"' PUT "/commandes/$CMD/statut" '{"statut":"VALIDEE"}'
check "Annuler la commande" 200 '"statut":"ANNULEE"' PUT "/commandes/$CMD/statut" '{"statut":"ANNULEE"}'
check "Stock réintégré après annulation (38 -> 40)" 200 '"stock":40' GET /produits/2
check "Transition interdite -> 409" 409 '"code":"TRANSITION_INVALIDE"' PUT "/commandes/$CMD/statut" '{"statut":"EXPEDIEE"}'
check "Statut inconnu -> 400" 400 '"code":"VALIDATION"' PUT "/commandes/$CMD/statut" '{"statut":"PERDUE"}'

echo "--- Concurrence : 20 commandes simultanées d'1 unité sur un stock de 12"
curl -s -X PUT -H "$J" -d '{"nom":"Ordinateur portable","description":"Ordinateur portable pour les études et le développement.","prix":1899.00,"categorie":"Informatique","stock":12}' "$API/produits/1" >/dev/null
for i in $(seq 1 20); do
  curl -s -o /dev/null -w '%{http_code}\n' -X POST -H "$J" -d "{\"client\":{\"nom\":\"Client $i\",\"email\":\"c$i@insat.tn\"},\"lignes\":[{\"produitId\":1,\"quantite\":1}]}" "$API/commandes" &
done > /tmp/concurrence.txt; wait
ok=$(grep -c 201 /tmp/concurrence.txt); ko=$(grep -c 409 /tmp/concurrence.txt)
echo "      201 Created : $ok   409 Conflict : $ko"
check "Aucune survente : stock final = 0" 200 '"stock":0' GET /produits/1
[ "$ok" = 12 ] && [ "$ko" = 8 ] && { PASS=$((PASS+1)); echo -e "\033[32m[OK]\033[0m  exactement 12 commandes acceptées et 8 refusées"; } || { FAIL=$((FAIL+1)); echo "[KO] répartition inattendue"; }

echo
echo "Résultat : $PASS réussis, $FAIL échoués"
[ "$FAIL" -eq 0 ]
