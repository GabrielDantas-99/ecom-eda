# Deploy no AWS EKS

## Pré-requisitos

- AWS CLI configurado com permissões EKS
- kubectl instalado
- Cluster EKS criado
- Metrics Server instalado (para HPA)

## 1. Configurar kubectl para o cluster EKS

```bash
aws eks update-kubeconfig --region <REGION> --name <CLUSTER_NAME>
```

## 2. Instalar Metrics Server (necessário para HPA)

```bash
kubectl apply -f https://github.com/kubernetes-sigs/metrics-server/releases/latest/download/components.yaml
```

## 3. Fazer push das imagens para o ECR

```bash
# Autenticar no ECR
aws ecr get-login-password --region <REGION> | \
  docker login --username AWS --password-stdin <AWS_ACCOUNT_ID>.dkr.ecr.<REGION>.amazonaws.com

# Build e push de cada serviço (da raiz do projeto)
for svc in catalog-service order-service inventory-service payment-service; do
  docker build -f services/$svc/Dockerfile -t $svc:1.0.0 .
  docker tag $svc:1.0.0 <AWS_ACCOUNT_ID>.dkr.ecr.<REGION>.amazonaws.com/$svc:1.0.0
  docker push <AWS_ACCOUNT_ID>.dkr.ecr.<REGION>.amazonaws.com/$svc:1.0.0
done
```

## 4. Atualizar as imagens nos manifests

Substitua `<AWS_ACCOUNT_ID>` e `<REGION>` nos arquivos YAML:

```bash
sed -i 's/<AWS_ACCOUNT_ID>/123456789012/g' infrastructure/k8s/base/*.yaml
sed -i 's/<REGION>/us-east-1/g' infrastructure/k8s/base/*.yaml
```

## 5. Atualizar o Secret com valores reais

Edite `infrastructure/k8s/base/secret.yaml` com as credenciais reais de produção.
Nunca commite este arquivo com valores reais.

## 6. Aplicar todos os manifests

```bash
kubectl apply -k infrastructure/k8s/base/
```

## 7. Verificar o deploy

```bash
# Status dos pods
kubectl get pods -n ecom-eda

# Status dos HPAs
kubectl get hpa -n ecom-eda

# Logs de um serviço
kubectl logs -n ecom-eda -l app=catalog-service --tail=100

# Descrever um pod com erro
kubectl describe pod -n ecom-eda <pod-name>
```

## 8. Atualizar uma imagem (zero downtime)

```bash
kubectl set image deployment/catalog-service \
  catalog-service=<AWS_ACCOUNT_ID>.dkr.ecr.<REGION>.amazonaws.com/catalog-service:1.0.1 \
  -n ecom-eda

# Acompanhar o rollout
kubectl rollout status deployment/catalog-service -n ecom-eda
```

## 9. Rollback em caso de problema

```bash
kubectl rollout undo deployment/catalog-service -n ecom-eda
```