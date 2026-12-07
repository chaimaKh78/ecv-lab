# Harness deployment manifests

Used by the Harness service `ecv-backend` (Kubernetes, K8s Manifest + values.yaml).
Same objects as `../k8s/`, but the images come from Docker Hub
(`chaima199/ecv-<service>:<run number>`) instead of being loaded into the nodes.
The namespace comes from the Harness infrastructure definition (`ecv-team-x`).
The frontend is not here yet: adding its build stage and deployment is the lab exercise.
