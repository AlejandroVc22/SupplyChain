# Despliegue backend en AWS EC2 (Free Tier)

Este documento deja el despliegue **reproducible** en el repositorio (infra + comandos), sin incluir secretos.

## Objetivo

- Subir imagen Docker del backend a **ECR**
- Correr backend en **EC2 Amazon Linux** con Docker (puerto `8080`)
- Usar **IAM Role** en EC2 para leer ECR (sin access keys en el servidor)

## Requisitos

- AWS CLI instalado en tu PC y con credenciales configuradas
- Docker Desktop en tu PC
- Una instancia EC2 con IP pública

## 1) Seguridad (Security Group inbound)

- **SSH (22)**: Source = *My IP*
- **Custom TCP (8080)**: Source = `0.0.0.0/0`

## 2) ECR (PC local)

Desde la raíz del proyecto:

```powershell
cd "C:\Users\Alejandro\Desktop\SupplyChain"
$REGION="us-east-1"

aws ecr create-repository --repository-name supplychain-backend --region $REGION

$ACCOUNT_ID=(aws sts get-caller-identity --query Account --output text)
$ECR="$ACCOUNT_ID.dkr.ecr.$REGION.amazonaws.com"
$REPO="$ECR/supplychain-backend"

aws ecr get-login-password --region $REGION | docker login --username AWS --password-stdin $ECR

docker build -t supplychain-backend .\backend
docker tag supplychain-backend:latest $REPO:latest
docker push $REPO:latest
```

## 3) IAM Role para EC2 (Console AWS)

Crear role:
- IAM → Roles → Create role
- Trusted entity: **AWS service**
- Use case: **EC2**
- Permissions: **AmazonEC2ContainerRegistryReadOnly**
- Name: `ec2-ecr-readonly`

Adjuntar role a la instancia:
- EC2 → Instances → (tu instancia)
- Actions → Security → Modify IAM role → `ec2-ecr-readonly`

## 4) Preparar la EC2 (SSH)

Conecta:

```powershell
ssh -i "$env:USERPROFILE\Downloads\Supply.pem" ec2-user@<PUBLIC_IP>
```

Instala Docker:

```bash
sudo dnf update -y
sudo dnf install -y docker unzip
sudo systemctl enable --now docker
sudo usermod -aG docker ec2-user
exit
```

Vuelve a entrar por SSH.

Instala AWS CLI en la EC2:

```bash
curl -s "https://awscli.amazonaws.com/awscli-exe-linux-x86_64.zip" -o "awscliv2.zip"
unzip -q awscliv2.zip
sudo ./aws/install
aws --version
```

Verifica que el role está adjunto (IMDSv2):

```bash
TOKEN=$(curl -s -X PUT "http://169.254.169.254/latest/api/token" -H "X-aws-ec2-metadata-token-ttl-seconds: 21600")
curl -s -H "X-aws-ec2-metadata-token: $TOKEN" http://169.254.169.254/latest/meta-data/iam/security-credentials/; echo
```

Debe imprimir `ec2-ecr-readonly`.

## 5) Pull + run del backend (EC2)

```bash
REGION=us-east-1
ACCOUNT_ID=684707794745
ECR="$ACCOUNT_ID.dkr.ecr.$REGION.amazonaws.com"
IMAGE="$ECR/supplychain-backend:latest"

aws ecr get-login-password --region "$REGION" | docker login --username AWS --password-stdin "$ECR"
docker pull "$IMAGE"

docker rm -f supplychain-backend 2>/dev/null || true
docker run -d --restart unless-stopped --name supplychain-backend -p 8080:8080 \
  -e JWT_SECRET="PON_UN_SECRETO_LARGO_AQUI" \
  -e JWT_EXPIRATION_HOURS="12" \
  -e JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=60 -Xms128m -Xmx512m" \
  "$IMAGE"
```

Probar en la EC2:

```bash
curl -i http://localhost:8080/api/ports
```

Debe devolver `403` sin token (esperado).

## 6) Actualizar despliegue (nueva versión)

1) En tu PC: build + push a ECR (paso 2)
2) En EC2:

```bash
docker pull "$IMAGE"
docker rm -f supplychain-backend
docker run -d --restart unless-stopped --name supplychain-backend -p 8080:8080 \
  -e JWT_SECRET="PON_UN_SECRETO_LARGO_AQUI" \
  -e JWT_EXPIRATION_HOURS="12" \
  -e JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=60 -Xms128m -Xmx512m" \
  "$IMAGE"
```

