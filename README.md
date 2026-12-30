# Shipment API (demo)

A small read-only REST API written in plain Java, using made-up shipment data. No frameworks or libraries.

## Run

Needs Java 17 or newer.

    java ShipmentApi.java

## Endpoints

- `GET /shipments` lists all shipments
- `GET /shipments?status=DELAYED` filters by status
- `GET /shipments/SH-1002` returns one shipment
