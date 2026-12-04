param(
    [string]$Base = 'http://127.0.0.1:18093/course-cms',
    [Parameter(Mandatory)][string]$Settings,
    [string]$Report,
    [switch]$KeepPublished
)
$ErrorActionPreference = 'Stop'
$results = [Collections.Generic.List[object]]::new()
$suffix = [guid]::NewGuid().ToString('N').Substring(0, 7)
$testPassword = 'Qa-' + [guid]::NewGuid().ToString('N')
$settingsData = Get-Content -LiteralPath $Settings -Raw | ConvertFrom-Json
$script:lastRequest = $null

function Session { return @{ Web = [Microsoft.PowerShell.Commands.WebRequestSession]::new(); Token = $null } }
function Check($name, $client, $method, $path, $expect = 200, $body = $null, [scriptblock]$assert = { $true }) {
    $headers = @{ Accept = 'application/json' }
    if ($client.Token) { $headers['X-CSRF-Token'] = $client.Token }
    $arguments = @{
        Uri = "$Base/api/$path"; WebSession = $client.Web; Method = $method; Headers = $headers
        SkipHttpErrorCheck = $true; TimeoutSec = 20
    }
    if ($null -ne $body) {
        $arguments.ContentType = 'application/json'
        $arguments.Body = [Text.Encoding]::UTF8.GetBytes(($body | ConvertTo-Json -Depth 8 -Compress))
    }
    $response = Invoke-WebRequest @arguments
    $payload = $response.Content | ConvertFrom-Json
    $script:lastRequest = [string]($response.Headers['X-Request-ID'] | Select-Object -First 1)
    $expectedCode = if ($expect -eq 200) { 0 } else { $expect }
    if ($response.StatusCode -ne $expect -or $payload.code -ne $expectedCode -or
        -not $script:lastRequest -or -not (& $assert $payload.data)) {
        throw "$name [$method $path] expected $expect, got $($response.StatusCode): $($payload.message)"
    }
    $results.Add([pscustomobject]@{ case = $name; method = $method; http = $response.StatusCode; passed = $true })
    Write-Host "$($response.StatusCode) $name"
    return ,$payload.data
}
function Login($name, $client, $credentials) {
    $profile = Check $name $client POST 'session' 200 $credentials { param($data) [bool]$data.csrfToken }
    $client.Token = $profile.csrfToken
    return $profile
}

$guest = Session
$admin = Session
$editor = Session
$reviewer = Session
$publisher = Session
$viewer = Session
$editorUser = @{ username = "ed_$suffix"; password = $testPassword }
$reviewUser = @{ username = "rv_$suffix"; password = $testPassword }
$publishUser = @{ username = "pb_$suffix"; password = $testPassword }
$viewerUser = @{ username = "rd_$suffix"; password = $testPassword }
$null = Check '健康检查' $guest GET 'status'
$null = Check '未登录访问用户管理' $guest GET 'users' 401
$null = Login '管理员登录' $admin @{ username = 'cms_admin'; password = $settingsData.admin }
$editorId = Check '注册编辑候选账号' $guest POST 'users' 200 $editorUser
$reviewId = Check '注册审核候选账号' $guest POST 'users' 200 $reviewUser
$publishId = Check '注册发布候选账号' $guest POST 'users' 200 $publishUser
$null = Check '读者账号注册' $guest POST 'users' 200 $viewerUser
$null = Check '用户名重复' $guest POST 'users' 409 $viewerUser
$null = Check '错误口令' $guest POST 'session' 401 @{ username = $viewerUser.username; password = 'Wrong-Password000' }
$null = Login '读者登录' $viewer $viewerUser
$null = Check '注册默认读者角色' $viewer GET 'session' 200 $null { param($data) $data.roles.Count -eq 1 -and $data.roles[0] -eq 'READER' }
$null = Check '读者禁止分配角色' $viewer PUT "users/$editorId/roles" 403 @{ roles = @('EDITOR') }
$null = Check '未知角色回滚' $admin PUT "users/$editorId/roles" 400 @{ roles = @('EDITOR','INVALID_ROLE') }
$null = Check '未知角色未覆盖原角色' $admin GET 'users?size=100' 200 $null {
    param($data)
    ($data.records | Where-Object id -eq $editorId).roleCodes -eq 'READER'
}
$null = Check '分配编辑角色' $admin PUT "users/$editorId/roles" 200 @{ roles = @('READER','EDITOR') }
$null = Check '分配审核角色' $admin PUT "users/$reviewId/roles" 200 @{ roles = @('READER','REVIEWER') }
$null = Check '分配发布角色' $admin PUT "users/$publishId/roles" 200 @{ roles = @('READER','PUBLISHER') }
$null = Login '编辑登录' $editor $editorUser
$null = Login '审核员登录' $reviewer $reviewUser
$null = Login '发布员登录' $publisher $publishUser

$rootForm = @{ parentId = $null; name = '运营公告'; slug = "bulletin-$suffix"; sortOrder = 40; enabled = $true }
$parent = Check '新增根分类' $admin POST 'categories' 200 $rootForm
$childForm = @{ parentId = $parent; name = '产品动态'; slug = "product-$suffix"; sortOrder = 5; enabled = $true }
$child = Check '新增子分类' $admin POST 'categories' 200 $childForm
$null = Check '多级分类结构' $guest GET 'categories' 200 $null {
    param($rows)
    ($rows | Where-Object id -eq $parent).children[0].id -eq $child
}
$bad = $rootForm.Clone(); $bad.parentId = $child
$null = Check '禁止分类环' $admin PUT "categories/$parent" 409 $bad
$null = Check '禁止删除含子分类的父级' $admin DELETE "categories/$parent" 409
$empty = Check '创建可删除分类' $admin POST 'categories' 200 @{
    parentId = $null; name = '删除检查'; slug = "temporary-$suffix"; sortOrder = 9; enabled = $true
}
$null = Check '删除空分类' $admin DELETE "categories/$empty" 200

$guide = @{ title = '内容发布规范 ' + $suffix; categoryId = $child; body = '本文介绍内部公告的编写与发布流程。发布前请核对日期、分类与适用范围。稿件经审核通过后进入发布工作台，由发布人员统一发布。' }
$sample = @{ title = '知识库使用指引 ' + $suffix; categoryId = $child; body = '通过工作台按标题、作者和分类检索文章。' }
$null = Check '读者不能建稿' $viewer POST 'articles' 403 $guide
$withoutToken = @{ Web = $editor.Web; Token = $null }
$null = Check '缺少请求令牌禁止写入' $withoutToken POST 'articles' 403 $guide
$a = Check '创建稿件 A' $editor POST 'articles' 200 $guide
$b = Check '创建稿件 B' $editor POST 'articles' 200 $sample
$null = Check '匿名无法读取草稿' $guest GET "articles/$a" 404
$guide.version = 0
$null = Check '编辑稿件和版本递增' $editor PUT "articles/$a" 200 $guide
$null = Check '陈旧版本拒绝' $editor PUT "articles/$a" 409 $guide
$null = Check '稿件 A 送审' $editor POST "articles/$a/submit" 200 @{ version = 1 }
$null = Check '待审列表与作者过滤' $reviewer GET "articles?scope=review&author=$($editorUser.username)" 200 $null {
    param($data) $data.total -eq 1 -and $data.records[0].id -eq $a
}
$null = Check '普通编辑无审核权限' $editor POST "articles/$a/review" 403 @{ version = 2; approved = $true }
$null = Check '审核员退回稿件' $reviewer POST "articles/$a/review" 200 @{ version = 2; approved = $false }
$guide.version = 3
$null = Check '退回后重新编辑' $editor PUT "articles/$a" 200 $guide
$null = Check '稿件 A 重新送审' $editor POST "articles/$a/submit" 200 @{ version = 4 }
$null = Check '审核员通过稿件' $reviewer POST "articles/$a/review" 200 @{ version = 5; approved = $true }
$mixed = @{ items = @(@{ id = $a; version = 6 }, @{ id = $b; version = 0 }) }
$null = Check '发布批次有草稿时拒绝' $publisher POST 'articles/publish-batch' 409 $mixed
$rejectedRequest = $lastRequest
$null = Check '批量回滚保留已通过状态' $editor GET "articles/$a" 200 $null {
    param($data) $data.status -eq 'APPROVED' -and $data.version -eq 6
}
$null = Check '回滚批次具备独立日志' $admin GET 'logs?action=ARTICLE_PUBLISH_BATCH' 200 $null {
    param($data) $data.records.requestId -contains $rejectedRequest
}
$null = Check '稿件 B 送审' $editor POST "articles/$b/submit" 200 @{ version = 0 }
$null = Check '审核稿件 B' $reviewer POST "articles/$b/review" 200 @{ version = 1; approved = $true }
$both = @{ items = @(@{ id = $a; version = 6 }, @{ id = $b; version = 2 }) }
$null = Check '两篇稿件同批次发布' $publisher POST 'articles/publish-batch' 200 $both
$null = Check '已发布文章公开可读' $guest GET "articles/$a" 200 $null {
    param($data) $data.status -eq 'PUBLISHED' -and $data.body -like '*公告*'
}
$null = Check '公开列表联查与条件分页' $guest GET "articles?q=$suffix&categoryId=$child&author=$($editorUser.username)&sort=title&size=1" 200 $null {
    param($data) $data.total -eq 2 -and $data.records.Count -eq 1 -and $data.records[0].categoryName -eq '产品动态'
}
$null = Check '公开列表超页为空' $guest GET "articles?q=$suffix&page=3&size=1" 200 $null {
    param($data) $data.total -eq 2 -and $data.records.Count -eq 0
}
$rootForm.enabled = $false
$null = Check '停用上级分类' $admin PUT "categories/$parent" 200 $rootForm
$null = Check '祖先停用时隐藏后代文章' $guest GET "articles/$a" 404
$rootForm.enabled = $true; $rootForm.sortOrder = 41
$null = Check '恢复上级分类和调整排序' $admin PUT "categories/$parent" 200 $rootForm
$null = Check '恢复分类后文章可见' $guest GET "articles/$a" 200
$null = Check '发布员下架稿件 B' $publisher POST "articles/$b/offline" 200 @{ version = 3 }
$null = Check '下架内容对读者不可见' $viewer GET "articles/$b" 404
$null = Check '逻辑删除下架稿件' $editor DELETE "articles/$b" 200 @{ version = 4 }
$null = Check '逻辑删除后作者也查不到' $editor GET "articles/$b" 404
$null = Check '存在文章引用的分类禁止删除' $admin DELETE "categories/$child" 409
$null = Check '日期动作组合筛选日志' $admin GET ("logs?action=ARTICLE_PUBLISH&from=" + (Get-Date -Format yyyy-MM-dd)) 200 $null {
    param($data) $data.records.targetId -contains $a -and $data.records.targetId -contains $b
}
$null = Check '读者无权查看日志' $viewer GET 'logs' 403
$null = Check '读者退出' $viewer DELETE 'session' 200
$null = Check '注销后原会话无效' $viewer GET 'session' 401
if (-not $KeepPublished) {
    $null = Check '测试收尾下架样例' $publisher POST "articles/$a/offline" 200 @{ version = 7 }
}

$summary = [ordered]@{
    date = (Get-Date -Format 'yyyy-MM-dd HH:mm:ss K')
    total = $results.Count; passed = $results.Count; cases = $results
    sampleArticleId = $a; sampleCategoryId = $child
}
if ($Report) { $summary | ConvertTo-Json -Depth 5 | Set-Content -LiteralPath $Report -Encoding utf8NoBOM }
Write-Host "PASS $($results.Count)/$($results.Count)"
