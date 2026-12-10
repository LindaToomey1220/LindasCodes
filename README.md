# route-driver-api

Spring Boot service for drivers, vehicles and route slots, backed by MongoDB. It answers "which driver is on route X (at time T)?".

## Data model

```
Route slot ──vehicleId──► Vehicle ──driverId──► Driver
```

- **Driver**: `driverId` (generated), `firstName`, `lastName`. First and last name together must be unique.
- **Vehicle**: `vehicleId` (supplied by the caller), `driverId`. A driver can have more than one vehicle.
- **Route slot**: `id` (generated), `routeId`, `vehicleId`, `startTime`, `endTime`. One `routeId` can have several slots.

Create in this order: driver, then vehicle, then route slot. Delete in the reverse order: a driver can't be deleted while a vehicle uses it, and a vehicle can't be deleted while a route slot uses it (both return `409`).

Rules when creating or updating a route slot:
- `startTime` must be before `endTime`.
- The vehicle must exist.
- A route can't have two slots that overlap in time.
- A vehicle can't be on two slots that overlap in time.
- Back-to-back slots (one ends at 12:00, the next starts at 12:00) are allowed.
- When updating, the slot isn't compared against itself, so you can extend or shorten it.

## Prerequisites

- Java 17
- Docker (Docker Desktop on Windows/macOS)

## Running locally

1. Start MongoDB:
   ```bash
   docker compose up -d
   ```
   This runs `mongo:8` as `route-driver-mongo`, exposed on `127.0.0.1:27016`.

2. Start the app:
   ```bash
   ./gradlew bootRun
   ```
   The `local` profile is on by default (`application.properties`), so the app runs on port **8081** and uses `mongodb://localhost:27016/route_driver`. Settings are in `src/main/resources/application-local.yml`.

   To use a different profile, set `SPRING_PROFILES_ACTIVE`.

3. To inspect the data directly, connect MongoDB Compass to `mongodb://localhost:27016` and open the `route_driver` database, or run:
   ```bash
   docker exec -it route-driver-mongo mongosh route_driver --eval "db.drivers.find()"
   ```

To stop MongoDB, run `docker compose down`. Add `-v` to delete the data as well.

## Endpoints

All endpoints are under `/api` and use JSON.

| Method | Path | Description |
|---|---|---|
| POST | `/api/drivers` | Create a driver |
| POST | `/api/vehicles` | Create a vehicle |
| POST | `/api/routes` | Create a route slot |
| GET | `/api/drivers` | List drivers |
| GET | `/api/vehicles` | List vehicles |
| GET | `/api/routes` | List route slots |
| GET | `/api/routes/{routeId}/drivers` | Drivers assigned to a route; add `?time=` for a specific time |
| PUT | `/api/drivers/{driverId}` | Update a driver's name |
| PUT | `/api/vehicles/{vehicleId}` | Change a vehicle's driver |
| PUT | `/api/routes/{id}` | Update a route slot |
| DELETE | `/api/drivers/{driverId}` | Delete a driver with no vehicles |
| DELETE | `/api/vehicles/{vehicleId}` | Delete a vehicle with no route slots |
| DELETE | `/api/routes/{id}` | Delete a route slot |

`PUT` replaces the whole record, so send every field. The ID in the URL decides which record is updated:
- **Drivers and route slots:** their IDs are generated, so any ID in the body is ignored.
- **Vehicles:** the body must include `vehicleId`, and it must match the URL. A vehicle's ID can't be changed; sending a different one returns `400`. To rename a vehicle, create the new one, move its route slots over, then delete the old one.

### Example requests

Create a driver. The response contains the generated `driverId`:
```bash
curl -i -X POST http://localhost:8081/api/drivers \
  -H "Content-Type: application/json" \
  -d '{"firstName": "Test", "lastName": "Driver"}'
```

Create a vehicle. Replace `<driverId>` with the value from the previous response:
```bash
curl -i -X POST http://localhost:8081/api/vehicles \
  -H "Content-Type: application/json" \
  -d '{"vehicleId": "V1", "driverId": "<driverId>"}'
```

Create a route slot:
```bash
curl -i -X POST http://localhost:8081/api/routes \
  -H "Content-Type: application/json" \
  -d '{"routeId": "R100", "vehicleId": "V1", "startTime": "2026-10-29T08:00:00Z", "endTime": "2026-10-29T12:00:00Z"}'
```

Find the driver on a route at a given time:
```bash
curl -i "http://localhost:8081/api/routes/R100/drivers?time=2026-10-29T09:00:00Z"
```

Find every driver ever assigned to a route:
```bash
curl -i http://localhost:8081/api/routes/R100/drivers
```

Update and delete:
```bash
curl -i -X PUT http://localhost:8081/api/drivers/<driverId> \
  -H "Content-Type: application/json" \
  -d '{"firstName": "Test", "lastName": "Renamed"}'

curl -i -X PUT http://localhost:8081/api/vehicles/V1 \
  -H "Content-Type: application/json" \
  -d '{"vehicleId": "V1", "driverId": "<anotherDriverId>"}'

curl -i -X PUT http://localhost:8081/api/routes/<id> \
  -H "Content-Type: application/json" \
  -d '{"routeId": "R100", "vehicleId": "V1", "startTime": "2026-10-29T08:00:00Z", "endTime": "2026-10-29T13:00:00Z"}'

curl -i -X DELETE http://localhost:8081/api/routes/<id>
curl -i -X DELETE http://localhost:8081/api/vehicles/V1
curl -i -X DELETE http://localhost:8081/api/drivers/<driverId>
```

List everything:
```bash
curl -i http://localhost:8081/api/drivers
curl -i http://localhost:8081/api/vehicles
curl -i http://localhost:8081/api/routes
```

`time` is an ISO-8601 date-time. If it has a `+` offset, URL-encode the `+` as `%2B`, for example `2026-10-29T09:00:00%2B01:00`.

## Responses and errors

| Status | When |
|---|---|
| 200 | Updated (or a successful `GET`) |
| 201 | Created |
| 204 | Deleted |
| 400 | Missing or blank fields, invalid JSON, invalid `time`, `startTime` not before `endTime`, or the referenced driver/vehicle doesn't exist |
| 404 | The driver, vehicle or route slot in the URL doesn't exist |
| 409 | Duplicate driver or vehicle, an overlapping route slot, or deleting a driver/vehicle that's still in use |

`driverId` on drivers and `id` on route slots are generated by the service. They're returned in responses, and any value sent in a request is ignored.

All errors use the same shape:
```json
{
  "timestamp": "2026-10-29T14:30:00.123Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "path": "/api/drivers",
  "fieldErrors": {
    "lastName": "must not be blank"
  }
}
```
`fieldErrors` only appears for validation failures.

## Design notes and limitations

- **Driver history:** the driver belongs to the vehicle, not the route slot. If a vehicle's driver changes, lookups for that vehicle's past slots return the new driver.
- **Duplicate protection:** for drivers and vehicles, unique indexes in MongoDB back up the service checks, so simultaneous duplicate requests are still rejected. Route overlaps are checked only in the service, because MongoDB has no index for "time ranges must not overlap". Two clashing slots created at exactly the same moment could both be saved.
- **Service dependencies:** services call each other in one direction only (routes → vehicles → drivers). The delete checks need to look the other way ("does any vehicle use this driver?"), so `DriverService` reads `VehicleRepository` and `VehicleService` reads `RouteRepository` directly, rather than creating a circular service dependency.
- **Deletes are blocked, not cascaded:** deleting a driver doesn't remove their vehicles or route slots. This avoids accidental mass deletion, and MongoDB can't cascade across collections atomically without transactions. As with overlaps, a record could be added between the "in use" check and the delete.
- **API bodies:** the MongoDB documents are used directly as request and response bodies, to keep the project small. Generated IDs are read-only in the JSON. In a larger service, separate request/response DTOs would keep the API independent of the storage model.
