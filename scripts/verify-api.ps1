param(
    [string]$BaseUrl = "http://localhost:8080"
)

$ErrorActionPreference = "Stop"

function Invoke-ApiCheck {
    param(
        [string]$Name,
        [string]$Method,
        [string]$Url,
        [string]$Body = $null,
        [int]$ExpectedStatus
    )

    $params = @{
        Uri             = $Url
        Method          = $Method
        UseBasicParsing = $true
    }
    if (-not [string]::IsNullOrEmpty($Body)) {
        $params.ContentType = "application/json"
        $params.Body = $Body
    }

    try {
        $response = Invoke-WebRequest @params
        $status = [int]$response.StatusCode
        $content = $response.Content
    } catch {
        if ($null -eq $_.Exception.Response) {
            throw
        }
        $status = [int]$_.Exception.Response.StatusCode
        $stream = $_.Exception.Response.GetResponseStream()
        $reader = New-Object System.IO.StreamReader($stream)
        $content = $reader.ReadToEnd()
        $reader.Close()
    }

    if ($status -ne $ExpectedStatus) {
        throw "[$Name] Expected HTTP $ExpectedStatus, got $status. Body: $content"
    }

    Write-Host "PASS [$status] $Name" -ForegroundColor Green
    return $content
}

# 1. Create Mira Sen
$miraJson = Invoke-ApiCheck -Name "Create Mira Sen" -Method "POST" -Url "$BaseUrl/api/profiles" `
    -Body '{"name":"Mira Sen","email":"mira@example.test","bio":"Independent documentary filmmaker","tags":["documentary"]}' `
    -ExpectedStatus 201
$mira = $miraJson | ConvertFrom-Json
$miraId = $mira.id

# 2. Duplicate email conflict (case-insensitive)
Invoke-ApiCheck -Name "Duplicate email rejected" -Method "POST" -Url "$BaseUrl/api/profiles" `
    -Body '{"name":"Mira Clone","email":"MIRA@example.test","bio":"Dup","tags":["documentary"]}' `
    -ExpectedStatus 409 | Out-Null

# 3. Invalid input
Invoke-ApiCheck -Name "Invalid email rejected" -Method "POST" -Url "$BaseUrl/api/profiles" `
    -Body '{"name":"Bad","email":"not-an-email","bio":"Invalid","tags":["doc"]}' `
    -ExpectedStatus 400 | Out-Null

# 4. Missing profile
Invoke-ApiCheck -Name "Missing profile 404" -Method "GET" -Url "$BaseUrl/api/profiles/999999" -ExpectedStatus 404 | Out-Null

# 5. Mixed-case tag search and empty result
Invoke-ApiCheck -Name "Profile mixed-case tag search" -Method "GET" -Url "$BaseUrl/api/profiles/search?tag=DoCuMeNtArY" -ExpectedStatus 200 | Out-Null
$emptyProfiles = Invoke-ApiCheck -Name "Profile search no match" -Method "GET" -Url "$BaseUrl/api/profiles/search?tag=does-not-exist" -ExpectedStatus 200
if ($emptyProfiles.Trim() -ne "[]") { throw "Expected empty array [], got $emptyProfiles" }

# 6. PUT and PATCH on profile
Invoke-ApiCheck -Name "Replace profile (PUT)" -Method "PUT" -Url "$BaseUrl/api/profiles/$miraId" `
    -Body '{"name":"Mira Sen","email":"mira@example.test","bio":"Independent documentary filmmaker and editor","tags":["documentary","non-fiction"]}' `
    -ExpectedStatus 200 | Out-Null

$patchedProfile = (Invoke-ApiCheck -Name "Patch profile bio only" -Method "PATCH" -Url "$BaseUrl/api/profiles/$miraId" `
    -Body '{"bio":"Based in Bengaluru"}' -ExpectedStatus 200) | ConvertFrom-Json
if ($patchedProfile.name -ne "Mira Sen" -or $patchedProfile.bio -ne "Based in Bengaluru") {
    throw "Patch did not preserve expected fields: $($patchedProfile | ConvertTo-Json)"
}

$clearedBio = (Invoke-ApiCheck -Name "Patch profile bio null clears field" -Method "PATCH" -Url "$BaseUrl/api/profiles/$miraId" `
    -Body '{"bio":null}' -ExpectedStatus 200) | ConvertFrom-Json
if ($null -ne $clearedBio.bio) {
    throw "Expected bio to be null, got '$($clearedBio.bio)'"
}

Invoke-ApiCheck -Name "Patch profile required name null rejected" -Method "PATCH" -Url "$BaseUrl/api/profiles/$miraId" `
    -Body '{"name":null}' -ExpectedStatus 400 | Out-Null

# 7. Create Night Market under Mira Sen
$nightMarketJson = Invoke-ApiCheck -Name "Create Night Market" -Method "POST" -Url "$BaseUrl/api/listings" `
    -Body "{`"title`":`"Night Market`",`"synopsis`":`"Short documentary about an evening market`",`"tags`":[`"short-film`"],`"ownerId`":$miraId}" `
    -ExpectedStatus 201
$nightMarket = $nightMarketJson | ConvertFrom-Json
$entryId = $nightMarket.id

# 8. Unknown owner check
Invoke-ApiCheck -Name "Create listing unknown owner 404" -Method "POST" -Url "$BaseUrl/api/listings" `
    -Body '{"title":"Ghost","synopsis":"Missing owner","tags":["short-film"],"ownerId":999999}' `
    -ExpectedStatus 404 | Out-Null
Invoke-ApiCheck -Name "Listings by unknown owner 404" -Method "GET" -Url "$BaseUrl/api/listings/by-owner/999999" -ExpectedStatus 404 | Out-Null

# 9. Retrieve by tag and owner
Invoke-ApiCheck -Name "Listing mixed-case tag search" -Method "GET" -Url "$BaseUrl/api/listings/search?tag=ShOrT-FiLm" -ExpectedStatus 200 | Out-Null
Invoke-ApiCheck -Name "Listings by existing owner" -Method "GET" -Url "$BaseUrl/api/listings/by-owner/$miraId" -ExpectedStatus 200 | Out-Null

# 10. PATCH listing
Invoke-ApiCheck -Name "Patch listing title only" -Method "PATCH" -Url "$BaseUrl/api/listings/$entryId" `
    -Body '{"title":"Night Market: Extended Cut"}' -ExpectedStatus 200 | Out-Null
Invoke-ApiCheck -Name "Patch listing required ownerId null rejected" -Method "PATCH" -Url "$BaseUrl/api/listings/$entryId" `
    -Body '{"ownerId":null}' -ExpectedStatus 400 | Out-Null

Write-Host "`nAll API checks passed! Restart the app now and GET $BaseUrl/api/listings/by-owner/$miraId to confirm persistence." -ForegroundColor Cyan
