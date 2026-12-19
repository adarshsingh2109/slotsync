# SlotSync — Local API Demonstration

Start the application using Docker Compose before running these commands in PowerShell.

## 1. Prepare demo accounts

```powershell
$base = "http://localhost:8080"
$suffix = [Guid]::NewGuid().ToString("N").Substring(0,8)
$adminEmail = "admin-$suffix@example.com"
$userEmail = "student-$suffix@example.com"
$password = "DemoPassword123!"

foreach ($email in @($adminEmail, $userEmail)) {
    $body = @{
        name = "Demo User"
        email = $email
        password = $password
    } | ConvertTo-Json

    Invoke-RestMethod -Uri "$base/api/auth/register" -Method POST -ContentType "application/json" -Body $body
}
```

The unique email addresses allow the demonstration to be repeated.

## 2. Provision a local administrator

```powershell
docker compose exec -T db psql -U slotsync -d slotsync -c "UPDATE users SET role = 'ADMIN' WHERE email = '$adminEmail';"
```

This is administrative provisioning for local development, not a public API.

## 3. Authenticate both users

```powershell
$adminBody = @{
    email = $adminEmail
    password = $password
} | ConvertTo-Json

$userBody = @{
    email = $userEmail
    password = $password
} | ConvertTo-Json

$adminToken = (Invoke-RestMethod -Uri "$base/api/auth/login" -Method POST -ContentType "application/json" -Body $adminBody).accessToken

$userToken = (Invoke-RestMethod -Uri "$base/api/auth/login" -Method POST -ContentType "application/json" -Body $userBody).accessToken
```

## 4. Create a resource

```powershell
$resourceBody = @{
    name = "Demo Lab $suffix"
    description = "A demonstration resource"
} | ConvertTo-Json

$resource = Invoke-RestMethod -Uri "$base/api/admin/resources" -Method POST -ContentType "application/json" -Headers @{Authorization="Bearer $adminToken"} -Body $resourceBody
```

## 5. Create a future slot

```powershell
$start = [DateTime]::UtcNow.AddDays(1)

$slotBody = @{
    resourceId = $resource.id
    startTime = $start.ToString("o")
    endTime = $start.AddHours(1).ToString("o")
} | ConvertTo-Json

$slot = Invoke-RestMethod -Uri "$base/api/admin/slots" -Method POST -ContentType "application/json" -Headers @{Authorization="Bearer $adminToken"} -Body $slotBody
```

## 6. Reserve the slot

```powershell
$headers = @{
    Authorization = "Bearer $userToken"
    "Idempotency-Key" = "demo-$suffix"
}

$bookingBody = @{slotId=$slot.id} | ConvertTo-Json

$first = Invoke-WebRequest -Uri "$base/api/reservations" -Method POST -ContentType "application/json" -Headers $headers -Body $bookingBody -UseBasicParsing

$first.StatusCode
$first.Content
```

Expected: HTTP 201 and a confirmed reservation.

## 7. Replay the request

```powershell
$second = Invoke-WebRequest -Uri "$base/api/reservations" -Method POST -ContentType "application/json" -Headers $headers -Body $bookingBody -UseBasicParsing

$second.StatusCode
$second.Content
```

Expected: HTTP 200 and the same reservation ID.

## 8. Verify database consistency

```powershell
docker compose exec -T db psql -U slotsync -d slotsync -c "SELECT id, user_id, slot_id, status FROM reservations WHERE slot_id = $($slot.id);"
```

Expected: Exactly one confirmed reservation.

The demonstration proves that a repeated booking request does not create duplicate database records.
