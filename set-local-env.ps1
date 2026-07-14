$env:DB_URL="jdbc:mysql://localhost:3306/lab_management?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true"
$env:DB_USERNAME="root"
$env:DB_PASSWORD="12341234"

$env:REDIS_HOST="localhost"
$env:REDIS_PORT="6379"
$env:REDIS_PASSWORD=""

$env:JWT_SECRET="Fg9zwGvK9anc5EQQKYz/vw+nNCd7st53e7Qy6CAXz1gq7qfzVCrVM/Z5uifAsb67"
$env:FACE_SERVICE_URL="http://localhost:8090"
$env:FACE_EMBEDDING_KEY_BASE64="UBCRWNwFI2WHxl7RFIRZS/3jw0QCsk+5co/2f6wq8NU="
Remove-Item Env:SPRING_PROFILES_ACTIVE -ErrorAction SilentlyContinue

Write-Host "本地环境变量已经加载"