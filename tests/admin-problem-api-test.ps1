param(
    [string]$BaseUrl = 'http://localhost:9200'
)

$ErrorActionPreference = 'Stop'
$script:Pass = 0
$script:Fail = 0

function Write-Result {
    param([bool]$Ok, [string]$Name, [string]$Detail = '')
    if ($Ok) {
        $script:Pass++
        Write-Output ("PASS  " + $Name)
    } else {
        $script:Fail++
        Write-Output ("FAIL  " + $Name + "  " + $Detail)
    }
}

function Invoke-Json {
    param([string]$Method, [string]$Url, $Body = $null, [hashtable]$Headers = @{})
    $params = @{ Uri = $Url; Method = $Method; Headers = $Headers; UseBasicParsing = $true }
    if ($null -ne $Body) {
        $params.ContentType = 'application/json'
        $params.Body = ($Body | ConvertTo-Json -Depth 6)
    }
    return Invoke-RestMethod @params
}

# 1. login
try {
    $login = Invoke-Json -Method 'Post' -Url ($BaseUrl + '/api/user/login') -Body @{ username = 'admin'; password = '123456' }
    $ok = ($login.code -eq 200) -and -not [string]::IsNullOrWhiteSpace($login.data.token)
    Write-Result $ok 'login admin/123456' ('code=' + $login.code)
    $token = $login.data.token
} catch {
    Write-Result $false 'login admin/123456' $_.Exception.Message
    Write-Output ('TOTAL: pass=' + $script:Pass + ' fail=' + $script:Fail)
    exit 1
}

$headers = @{ Authorization = 'Bearer ' + $token }

# 2. public problem list
try {
    $list = Invoke-Json -Method 'Get' -Url ($BaseUrl + '/api/problem/list?page=1&size=20') -Headers $headers
    Write-Result ($list.code -eq 200 -and $null -ne $list.data.records) 'list problems' ('code=' + $list.code)
} catch {
    Write-Result $false 'list problems' $_.Exception.Message
}

# 3. load tag options
$tagIds = @()
try {
    $tags = Invoke-Json -Method 'Get' -Url ($BaseUrl + '/api/tag/tags') -Headers $headers
    foreach ($group in $tags.data.PSObject.Properties) {
        foreach ($t in $group.Value) {
            if ($tagIds.Count -lt 2) { $tagIds += [string]$t.id }
        }
    }
    Write-Result ($tagIds.Count -ge 1) 'load tag options' ('tagIds=' + ($tagIds -join ','))
} catch {
    Write-Result $false 'load tag options' $_.Exception.Message
}

$stamp = [DateTimeOffset]::UtcNow.ToUnixTimeMilliseconds()
$title = 'API_TEST_' + $stamp

# 4. create problem with tags
$problemId = $null
try {
    $createBody = @{
        title = $title
        description = 'api test'
        inputDesc = ''
        outputDesc = ''
        hint = ''
        timeLimit = 1000
        memoryLimit = 262144
        difficulty = 'easy'
        isPublic = 1
        tagIds = $tagIds
    }
    $created = Invoke-Json -Method 'Post' -Url ($BaseUrl + '/api/problem') -Body $createBody -Headers $headers
    $problemId = [string]$created.data.id
    Write-Result ($created.code -eq 200 -and -not [string]::IsNullOrWhiteSpace($problemId)) 'create problem with tags' ('code=' + $created.code + ' id=' + $problemId)
} catch {
    Write-Result $false 'create problem with tags' $_.Exception.Message
}

if ($problemId) {
    # 5. created tags persisted
    try {
        $detail = Invoke-Json -Method 'Get' -Url ($BaseUrl + '/api/problem/' + $problemId) -Headers $headers
        $saved = @($detail.data.tags | ForEach-Object { [string]$_.id })
        $match = ($saved.Count -eq $tagIds.Count) -and (($saved | Sort-Object) -join ',' -eq ($tagIds | Sort-Object) -join ',')
        Write-Result $match 'created problem tags persisted' ('saved=' + ($saved -join ','))
    } catch {
        Write-Result $false 'created problem tags persisted' $_.Exception.Message
    }

    # 6. update problem tags
    $updatedTagIds = @()
    if ($tagIds.Count -ge 1) { $updatedTagIds = @($tagIds[0]) }
    try {
        $updateBody = @{
            title = $title
            description = 'api test updated'
            inputDesc = ''
            outputDesc = ''
            hint = ''
            timeLimit = 2000
            memoryLimit = 524288
            difficulty = 'medium'
            isPublic = 1
            tagIds = $updatedTagIds
        }
        $updated = Invoke-Json -Method 'Put' -Url ($BaseUrl + '/api/problem/' + $problemId) -Body $updateBody -Headers $headers
        Write-Result ($updated.code -eq 200) 'update problem tags' ('code=' + $updated.code)
    } catch {
        Write-Result $false 'update problem tags' $_.Exception.Message
    }

    # 7. updated tags persisted
    try {
        $detail2 = Invoke-Json -Method 'Get' -Url ($BaseUrl + '/api/problem/' + $problemId) -Headers $headers
        $saved2 = @($detail2.data.tags | ForEach-Object { [string]$_.id })
        $match2 = ($saved2.Count -eq $updatedTagIds.Count) -and (($saved2 | Sort-Object) -join ',' -eq ($updatedTagIds | Sort-Object) -join ',')
        Write-Result $match2 'updated problem tags persisted' ('saved=' + ($saved2 -join ','))
    } catch {
        Write-Result $false 'updated problem tags persisted' $_.Exception.Message
    }

    # 8. delete problem
    try {
        $deleted = Invoke-Json -Method 'Delete' -Url ($BaseUrl + '/api/problem/' + $problemId) -Headers $headers
        Write-Result ($deleted.code -eq 200) 'delete problem' ('code=' + $deleted.code)
    } catch {
        Write-Result $false 'delete problem' $_.Exception.Message
    }

    # 9. deleted problem should not be visible
    try {
        $gone = Invoke-Json -Method 'Get' -Url ($BaseUrl + '/api/problem/' + $problemId) -Headers $headers
        Write-Result $false 'deleted problem not visible' ('still returns code=' + $gone.code)
    } catch {
        Write-Result $true 'deleted problem not visible' $_.Exception.Message
    }

    # 10. deleted problem should not appear in list
    try {
        $list2 = Invoke-Json -Method 'Get' -Url ($BaseUrl + '/api/problem/list?page=1&size=50&title=' + $title) -Headers $headers
        $found = @($list2.data.records | Where-Object { $_.id -eq $problemId })
        Write-Result ($found.Count -eq 0) 'deleted problem not in list'
    } catch {
        Write-Result $false 'deleted problem not in list' $_.Exception.Message
    }
}

Write-Output '----------------------------------------'
Write-Output ('TOTAL: pass=' + $script:Pass + ' fail=' + $script:Fail)
if ($script:Fail -gt 0) { exit 1 }
exit 0
