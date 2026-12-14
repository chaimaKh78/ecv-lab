# ECV backend: Helm chart deployed with GitOps (Argo CD)

- `templates/`: the Kubernetes manifests (MySQL, secrets, Eureka, gateway, user/post/message services).
- `values.yaml`: **the deployed version**. `tag` = the Harness run number that built the images
  (`chaima199/ecv-<service>:<tag>` on Docker Hub).
- Argo CD (namespace `argocd`) watches this folder on GitHub and syncs it into namespace `ecv-team-x`.
- To deploy a new version: change `tag` and push. To roll back: put the previous tag back and push.
- The frontend is not in the chart yet (lab exercise).
