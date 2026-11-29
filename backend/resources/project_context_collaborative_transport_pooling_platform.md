# Project Context: Collaborative Logistics & Transport Pooling Platform

## 1. Overview
This project is a **collaborative logistics and transport pooling (*mutualisation*) platform** designed for agricultural or commercial **cooperatives**. Its primary goal is to optimize delivery routes, maximize vehicle load capacities, reduce transportation costs, and transparently split expenses across participating cooperatives.

---

## 2. Core Functional Domains

### A. Pre-Trip Simulation & Optimization (`Simulation`)
* Evaluates potential shared routes before operational commitment.
* Compares standalone transport costs (`cout_isole`) against pooled transport costs (`cout_mutualise`) to calculate estimated financial savings (`economie_estimee`).

### B. Route Execution & Order Grouping (`Tournee`, `Arret`, `TourneeCommande`)
* **Route Planning:** Manages delivery routes (`Tournee`) tracking departure/arrival dates, lifecycle status, total distance, and total cost.
* **Stop Management:** Tracks ordered geographic stops (`Arret`) with latitude/longitude coordinates, stop types, and planned vs. actual arrival times (`heure_prevue`, `heure_reelle`).
* **Order Consolidation:** Groups external customer orders (`TourneeCommande` referencing `commande_id`) with cargo weight (`poids_charge`) and volume (`volume_charge`), enforcing the MVP invariant that **an order can only be assigned to one active route at a time**.

### C. Multi-Cooperative Governance & Cost Sharing (`ValidationMutualisation`, `RepartitionCout`)
* **Shared Route Approval:** Requires explicit agreement (`ValidationMutualisation`) from each participating cooperative (`cooperative_id`) before a pooled route can proceed.
* **Financial Cost Allocation:** Splits the total route cost (`cout_total`) among participating cooperatives (`RepartitionCout`) based on defined calculation methods (`methode`), recording both the exact amount (`montant`) and share (`pourcentage`).

### D. Fleet & Driver Scheduling (`Vehicule`, `Maintenance`, `Chauffeur`, `Disponibilite`, `AffectationVehicule`)
* **Fleet & Maintenance Management:** Tracks vehicle specifications (`immatriculation`, `type`, `capacite_kg`, `capacite_m3`, `consommation`, `statut`) and scheduled or ongoing maintenance periods (`Maintenance`).
* **Driver & Availability Management:** Manages driver profiles (`Chauffeur` linked to identity management via `keycloak_id`, contact details, and license numbers) alongside declared availability windows (`Disponibilite`).
* **Conflict-Free Assignment:** Associates vehicles and drivers over specific time windows (`AffectationVehicule`), enforcing the invariant that **neither a vehicle nor a driver can have overlapping assignments**.

---

## 3. Architectural & DDD Characteristics
* **Domain-Driven Design (DDD) Alignment:** The system naturally partitions into distinct Bounded Contexts (Fleet Management, Driver Management, Scheduling/Assignments, Route Execution, Pre-Trip Simulation, and Cost Allocation).
* **Loose Coupling via External References:** Cross-context entities communicate strictly via external identifiers without cross-database SQL foreign keys (e.g., `commande_id`, `cooperative_id`, `keycloak_id`).
* **Deployment Flexibility:** The clean Bounded Context boundaries allow the system to be implemented either as a **Modular Monolith** (for rapid MVP delivery and lower operational overhead) or as **independent Microservices** communicating via domain events.