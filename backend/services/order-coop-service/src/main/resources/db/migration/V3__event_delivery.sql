CREATE TABLE order_outbox (
 event_id uuid PRIMARY KEY, event_type text NOT NULL, aggregate_id bigint NOT NULL,
 payload jsonb NOT NULL, created_at timestamptz NOT NULL DEFAULT now(),
 state text NOT NULL DEFAULT 'PENDING' CHECK (state IN ('PENDING','PUBLISHED')),
 attempts integer NOT NULL DEFAULT 0, next_attempt timestamptz NOT NULL DEFAULT now(),
 published_at timestamptz, last_error text, UNIQUE(event_type,aggregate_id)
);
CREATE INDEX order_outbox_pending ON order_outbox(next_attempt,created_at) WHERE state='PENDING';
CREATE TABLE order_processed_event (
 consumer text NOT NULL, event_id varchar(160) NOT NULL, fingerprint char(64) NOT NULL,
 processed_at timestamptz NOT NULL DEFAULT now(), PRIMARY KEY(consumer,event_id)
);
CREATE TABLE order_tracking (
 commande_id bigint PRIMARY KEY REFERENCES commande(id), tournee_id bigint NOT NULL,
 route_at timestamptz, livraison_id bigint, statut_livraison text, delivery_at timestamptz,
 synced_at timestamptz NOT NULL DEFAULT now()
);
-- Reserved for finalized, versioned shares; ingestion awaits the producer contract.
CREATE TABLE order_finalized_share (
 source_id text NOT NULL, revision bigint NOT NULL CHECK(revision>0),
 tournee_id bigint NOT NULL, cooperative_id bigint NOT NULL REFERENCES cooperative(id),
 amount numeric NOT NULL CHECK(amount>=0), currency char(3) NOT NULL,
 event_id uuid NOT NULL UNIQUE, finalized_at timestamptz NOT NULL,
 PRIMARY KEY(source_id, revision)
);
