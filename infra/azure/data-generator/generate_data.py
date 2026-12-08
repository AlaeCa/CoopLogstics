#!/usr/bin/env python3
"""Générateur de données synthétiques CoopLogistics (conforme aux MCD).
Aucune donnée réelle : les colonnes personnelles sont remplacées par des hachages.
Usage : python3 generate_data.py [dossier_sortie]
"""
import csv, hashlib, json, os, random, sys
from datetime import datetime, timedelta

random.seed(42)
OUT = sys.argv[1] if len(sys.argv) > 1 else "data"
os.makedirs(OUT, exist_ok=True)

START = datetime(2026, 9, 1)
END = datetime(2026, 12, 7)
FMT = "%Y-%m-%d %H:%M:%S"
SPAN = int((END - START).total_seconds())

def rdate(a=START, b=END):
    s = int((b - a).total_seconds())
    return a + timedelta(seconds=random.randint(0, max(s, 1)))

def f(d):
    return d.strftime(FMT) if d else ""

def h(value):
    return hashlib.sha256(f"coop-{value}".encode()).hexdigest()[:12]

CITIES = {
    "Casablanca": (33.5731, -7.5898), "Rabat": (34.0209, -6.8416),
    "Sale": (34.0531, -6.7985), "Kenitra": (34.2610, -6.5802),
    "Temara": (33.9287, -6.9066), "Mohammedia": (33.6866, -7.3830),
    "Marrakech": (31.6295, -7.9811), "Fes": (34.0331, -5.0003),
    "Meknes": (33.8935, -5.5473), "Tanger": (35.7595, -5.8340),
    "Agadir": (30.4278, -9.5981), "Oujda": (34.6814, -1.9086),
}
CITY_NAMES = list(CITIES)

tables = {}   # nom -> (schema, entetes, lignes)

def add(schema, name, headers, rows):
    tables[name] = (schema, headers, rows)

# ---------------- ORDER ----------------
coops = []
for i in range(1, 9):
    c = random.choice(CITY_NAMES)
    created = rdate(START - timedelta(days=200), START)
    coops.append([i, f"COOP-{i:03d}", f"{random.randint(10**14, 10**15-1)}", c,
                  random.choice(["ACTIVE"] * 7 + ["SUSPENDUE"]), f(created), f(created)])
add("order", "cooperative", ["id", "code", "ice", "ville", "statut", "created_at", "updated_at"], coops)

users = []
for i in range(1, 31):
    coop = random.choice(coops)
    created = rdate(START - timedelta(days=150), START)
    users.append([i, h(f"kc-{i}"), coop[0], random.choice(["COOP_ADMIN", "COOP_USER", "COOP_USER"]),
                  f(created), f(created)])
add("order", "utilisateur", ["id", "keycloak_id_hash", "cooperative_id", "role", "created_at", "updated_at"], users)

addresses = []
for i in range(1, 61):
    c = random.choice(CITY_NAMES)
    lat, lon = CITIES[c]
    created = rdate(START - timedelta(days=100), END)
    addresses.append([i, c, round(lat + random.uniform(-0.05, 0.05), 2),
                      round(lon + random.uniform(-0.05, 0.05), 2), f(created), f(created)])
add("order", "adresse", ["id", "ville", "latitude", "longitude", "created_at", "updated_at"], addresses)

commandes, colis = [], []
colis_id = 1
for i in range(1, 501):
    created = rdate(START, END - timedelta(days=1))
    coop = random.choice(coops)
    o, d = random.sample(addresses, 2)
    age = (END - created).days
    if age > 20:
        statut = random.choices(["LIVREE", "ANNULEE"], [93, 7])[0]
    elif age > 7:
        statut = random.choices(["LIVREE", "EN_TRANSIT", "AFFECTEE", "ANNULEE"], [70, 10, 15, 5])[0]
    else:
        statut = random.choices(["CREEE", "AFFECTEE", "EN_TRANSIT", "LIVREE"], [40, 30, 20, 10])[0]
    n_colis = random.randint(1, 4)
    poids = vol = 0.0
    for _ in range(n_colis):
        p = round(random.uniform(2, 120), 1)
        v = round(p / random.uniform(60, 200), 2)
        poids += p; vol += v
        colis.append([colis_id, f"TRK-{colis_id:06d}", i, random.choice(["Huile d'olive", "Conserves", "Textile", "Poterie", "Dattes", "Argan", "Mobilier", "Epices"]),
                      p, v, random.choice(["true", "false", "false", "false"]),
                      random.choice(["true", "false", "false", "false", "false"]), f(created), f(created)])
        colis_id += 1
    upd = created + timedelta(hours=random.randint(1, 96))
    if upd > END: upd = END
    commandes.append([i, f"CMD-2026-{i:04d}", f(created), statut, round(poids, 1), round(vol, 2),
                      (created + timedelta(days=random.randint(1, 5))).strftime("%Y-%m-%d"),
                      coop[0], o[0], d[0], f(created), f(upd)])
add("order", "commande", ["id", "reference", "date_creation", "statut", "poids_total", "volume_total",
                          "livraison_souhaitee", "cooperative_id", "adresse_origine_id", "adresse_destination_id",
                          "created_at", "updated_at"], commandes)
add("order", "colis", ["id", "code_suivi", "commande_id", "designation", "poids", "volume", "fragile",
                       "perissable", "created_at", "updated_at"], colis)

factures = []
fid = 1
for coop in coops:
    for m in (9, 10, 11):
        emission = datetime(2026, m, 28, 10, 0, 0)
        montant = round(random.uniform(1500, 12000), 2)
        statut = "PAYEE" if m < 11 and random.random() > 0.15 else ("EN_ATTENTE" if m == 11 else "EN_RETARD")
        factures.append([fid, f"FAC-2026-{fid:04d}", f(emission), montant, statut, coop[0], f(emission), f(emission + timedelta(days=random.randint(0, 20)))])
        fid += 1
add("order", "facture", ["id", "numero", "date_emission", "montant_total", "statut_paiement", "cooperative_id",
                         "created_at", "updated_at"], factures)

reclams = []
for i in range(1, 26):
    cmd = random.choice([c for c in commandes if c[3] in ("LIVREE", "EN_TRANSIT")])
    created = datetime.strptime(cmd[2], FMT) + timedelta(days=random.randint(1, 6))
    if created > END: created = END
    reclams.append([i, random.choice(["RETARD", "COLIS_ENDOMMAGE", "COLIS_MANQUANT", "FACTURATION"]),
                    random.choice(["OUVERTE", "EN_COURS", "RESOLUE", "RESOLUE"]), cmd[0], f(created), f(created)])
add("order", "reclamation", ["id", "type", "statut", "commande_id", "created_at", "updated_at"], reclams)

# ---------------- FLEET ----------------
vehicules = []
for i in range(1, 16):
    typ, cap_kg, cap_m3, conso = random.choice([("CAMION", 3500, 22, 28.0), ("CAMION", 5000, 30, 32.5),
                                                ("FOURGON", 1200, 9, 12.0), ("FOURGON", 1500, 12, 13.5),
                                                ("UTILITAIRE", 800, 5, 9.5)])
    created = rdate(START - timedelta(days=400), START)
    vehicules.append([i, h(f"plate-{i}"), typ, cap_kg, cap_m3,
                      random.choice(["DISPONIBLE"] * 8 + ["MAINTENANCE", "EN_TOURNEE"]), conso, f(created), f(created)])
add("fleet", "vehicule", ["id", "immatriculation_hash", "type", "capacite_kg", "capacite_m3", "statut",
                          "consommation", "created_at", "updated_at"], vehicules)

chauffeurs = []
for i in range(1, 31):
    created = rdate(START - timedelta(days=300), START)
    chauffeurs.append([i, h(f"kc-drv-{i}"), h(f"permis-{i}"), random.choice(["ACTIF"] * 9 + ["INACTIF"]),
                       f(created), f(created)])
add("fleet", "chauffeur", ["id", "keycloak_id_hash", "numero_permis_hash", "statut", "created_at", "updated_at"], chauffeurs)

affect = []
for i in range(1, 41):
    v, c = random.choice(vehicules), random.choice(chauffeurs)
    d = rdate(START, END - timedelta(days=10))
    fin = d + timedelta(days=random.randint(5, 40))
    affect.append([i, v[0], c[0], f(d), f(fin) if fin < END else "", "TERMINEE" if fin < END else "ACTIVE", f(d), f(d)])
add("fleet", "affectation_vehicule", ["id", "vehicule_id", "chauffeur_id", "date_debut", "date_fin", "statut",
                                      "created_at", "updated_at"], affect)

dispos = []
for i in range(1, 121):
    c = random.choice(chauffeurs)
    d = rdate(START, END).replace(minute=0, second=0)
    dispos.append([i, c[0], f(d), f(d + timedelta(hours=random.choice([4, 8, 10]))),
                   random.choice(["DISPONIBLE"] * 4 + ["INDISPONIBLE"]), f(d), f(d)])
add("fleet", "disponibilite", ["id", "chauffeur_id", "date_debut", "date_fin", "statut", "created_at", "updated_at"], dispos)

maints = []
for i in range(1, 21):
    v = random.choice(vehicules)
    d = rdate(START, END - timedelta(days=3))
    fin = d + timedelta(days=random.randint(1, 4))
    maints.append([i, v[0], random.choice(["REVISION", "PNEUS", "FREINS", "VIDANGE", "REPARATION"]),
                   f(d), f(fin), "TERMINEE" if fin < END else "EN_COURS", f(d), f(fin)])
add("fleet", "maintenance", ["id", "vehicule_id", "type", "date_debut", "date_fin", "statut", "created_at", "updated_at"], maints)

# ---------------- ROUTING ----------------
assignables = [c for c in commandes if c[3] in ("AFFECTEE", "EN_TRANSIT", "LIVREE")]
random.shuffle(assignables)
tournees, arrets, tcmd, reparts, sims, valids = [], [], [], [], [], []
aid = tcid = rid = vid = 1
tid = 1
idx = 0
while idx < len(assignables) and tid <= 70:
    nb = random.randint(3, 9)
    group = assignables[idx:idx + nb]
    idx += nb
    if not group: break
    dep = max(datetime.strptime(g[2], FMT) for g in group) + timedelta(hours=random.randint(4, 36))
    if dep > END: dep = END - timedelta(hours=2)
    dist = round(random.uniform(30, 420), 1)
    veh = random.choice(vehicules)
    drv = random.choice(chauffeurs)
    cout = round(dist * random.uniform(4.5, 7.5), 2)
    statuts = {c[3] for c in group}
    statut = "TERMINEE" if statuts == {"LIVREE"} else ("EN_COURS" if "EN_TRANSIT" in statuts else "PLANIFIEE")
    fin = dep + timedelta(hours=round(dist / 55 + 2)) if statut == "TERMINEE" else None
    tournees.append([tid, f"TRN-{tid:04d}", f(dep), f(fin), statut, dist, cout, veh[0], drv[0], f(dep), f(fin or dep)])
    # arrêts
    t = dep
    for ordre, g in enumerate(group, 1):
        d_addr = next(a for a in addresses if a[0] == g[9])
        t += timedelta(minutes=random.randint(30, 90))
        reel = t + timedelta(minutes=random.randint(-10, 25)) if statut == "TERMINEE" else None
        arrets.append([aid, tid, ordre, "LIVRAISON", d_addr[2], d_addr[3], f(t), f(reel), f(dep), f(reel or dep)])
        aid += 1
        tcmd.append([tcid, tid, g[0], g[4], g[5], f(dep), f(dep)])
        tcid += 1
    # répartition des coûts par coopérative (au prorata du poids)
    by_coop = {}
    for g in group:
        by_coop[g[7]] = by_coop.get(g[7], 0) + g[4]
    total_w = sum(by_coop.values())
    for coop_id, w in by_coop.items():
        pct = round(100 * w / total_w, 2)
        reparts.append([rid, tid, coop_id, round(cout * w / total_w, 2), pct, "PRORATA_POIDS", f(dep), f(dep)])
        rid += 1
        valids.append([vid, tid, coop_id, random.choice(["VALIDEE"] * 8 + ["EN_ATTENTE", "REFUSEE"]),
                       f(dep - timedelta(hours=random.randint(2, 20))), f(dep), f(dep)])
        vid += 1
    # simulation
    cout_isole = round(cout * (1 + 0.25 * len(by_coop) + random.uniform(0.1, 0.4)), 2)
    sims.append([tid, tid, f(dep - timedelta(days=1)), cout_isole, cout, round(cout_isole - cout, 2), f(dep), f(dep)])
    tid += 1

add("routing", "tournee", ["id", "reference", "date_depart", "date_fin", "statut", "distance_totale", "cout_total",
                           "vehicule_id", "chauffeur_id", "created_at", "updated_at"], tournees)
add("routing", "arret", ["id", "tournee_id", "ordre", "type", "latitude", "longitude", "heure_prevue",
                         "heure_reelle", "created_at", "updated_at"], arrets)
add("routing", "tournee_commande", ["id", "tournee_id", "commande_id", "poids_charge", "volume_charge",
                                    "created_at", "updated_at"], tcmd)
add("routing", "repartition_cout", ["id", "tournee_id", "cooperative_id", "montant", "pourcentage", "methode",
                                    "created_at", "updated_at"], reparts)
add("routing", "simulation", ["id", "tournee_id", "date_simulation", "cout_isole", "cout_mutualise",
                              "economie_estimee", "created_at", "updated_at"], sims)
add("routing", "validation_mutualisation", ["id", "tournee_id", "cooperative_id", "statut", "date_validation",
                                            "created_at", "updated_at"], valids)

# ---------------- DELIVERY ----------------
tour_by_id = {t[0]: t for t in tournees}
cmd_to_tour = {r[2]: r[1] for r in tcmd}
cmd_by_id = {c[0]: c for c in commandes}
livraisons, preuves, incidents, notifs, gps = [], [], [], [], []
lid = pid = iid = 1
for cid, tid_ in cmd_to_tour.items():
    c = cmd_by_id[cid]
    t = tour_by_id[tid_]
    dep = datetime.strptime(t[2], FMT)
    if c[3] == "LIVREE":
        d = dep + timedelta(hours=random.randint(2, 10))
        if d > END: d = END
        livraisons.append([lid, cid, tid_, "LIVREE", f(d), f(dep), f(d)])
        preuves.append([pid, lid, f(d), round(CITIES[random.choice(CITY_NAMES)][0], 2),
                        round(CITIES[random.choice(CITY_NAMES)][1], 2), f(d), f(d)])
        pid += 1
    elif c[3] == "EN_TRANSIT":
        livraisons.append([lid, cid, tid_, "EN_COURS", "", f(dep), f(dep)])
    else:
        livraisons.append([lid, cid, tid_, "PLANIFIEE", "", f(dep), f(dep)])
    lid += 1
add("delivery", "livraison", ["id", "commande_id", "tournee_id", "statut", "date_livraison", "created_at", "updated_at"], livraisons)
add("delivery", "preuve_livraison", ["id", "livraison_id", "date_validation", "latitude", "longitude",
                                     "created_at", "updated_at"], preuves)

for _ in range(25):
    l = random.choice(livraisons)
    d = rdate(START, END)
    incidents.append([iid, l[0], random.choice(["RETARD", "COLIS_ABIME", "ADRESSE_INTROUVABLE", "PANNE", "CLIENT_ABSENT"]),
                      f(d), random.choice(["OUVERT", "TRAITE", "TRAITE"]), f(d), f(d)])
    iid += 1
add("delivery", "incident", ["id", "livraison_id", "type", "date_signalement", "statut", "created_at", "updated_at"], incidents)

gid = 1
for t in tournees:
    if t[4] == "PLANIFIEE": continue
    dep = datetime.strptime(t[2], FMT)
    lat, lon = random.choice(list(CITIES.values()))
    for k in range(random.randint(15, 45)):
        lat += random.uniform(-0.02, 0.02); lon += random.uniform(-0.02, 0.02)
        ts = dep + timedelta(minutes=5 * k)
        if ts > END: break
        gps.append([gid, t[0], round(lat, 3), round(lon, 3), f(ts), f(ts), f(ts)])
        gid += 1
add("delivery", "position_gps", ["id", "tournee_id", "latitude", "longitude", "horodatage", "created_at", "updated_at"], gps)

nid = 1
for u in users:
    for _ in range(random.randint(3, 12)):
        d = rdate(START, END)
        notifs.append([nid, h(f"user-{u[0]}"), random.choice(["EMAIL", "SMS", "PUSH"]),
                       random.choice(["COMMANDE_CREEE", "TOURNEE_AFFECTEE", "LIVRAISON_TERMINEE", "FACTURE_DISPONIBLE"]),
                       random.choice(["ENVOYEE"] * 9 + ["ECHEC"]), f(d), f(d), f(d)])
        nid += 1
add("delivery", "notification", ["id", "utilisateur_id_hash", "canal", "type", "statut", "date_envoi",
                                 "created_at", "updated_at"], notifs)

# ---------------- ECRITURE ----------------
manifest = []
print(f"{'schéma':10} {'table':26} {'lignes':>7}")
for name, (schema, headers, rows) in tables.items():
    with open(os.path.join(OUT, f"{name}.csv"), "w", newline="", encoding="utf-8") as fh:
        w = csv.writer(fh, lineterminator="\n")
        w.writerow(headers)
        w.writerows(rows)
    manifest.append({"schema": schema, "table": name})
    print(f"{schema:10} {name:26} {len(rows):>7}")
with open(os.path.join(OUT, "tables.json"), "w", encoding="utf-8") as fh:
    json.dump(manifest, fh, separators=(",", ":"))
print(f"\n{len(tables)} tables, {sum(len(r) for _,_,r in tables.values())} lignes au total -> {OUT}/")
