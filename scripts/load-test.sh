#!/bin/bash
# LinkLab K8s Load Test -- NOT USED in this year's Week 8 lab (it drives
# k8s/05-hpa.yml, which the lab no longer applies). Kept for reference only.
# Hammers the CPU-bound /api/load-test endpoint to trigger HPA scaling.
#
# Usage:
#   chmod +x scripts/load-test.sh
#   ./scripts/load-test.sh
#
# Watch in another terminal:
#   kubectl get hpa -n linklab -w
#   kubectl get pods -n linklab -w
#
# You should see replicas climb from 2 toward 6 as CPU exceeds 50%.
# Stop this script (Ctrl+C) and watch replicas scale back down.

REQUESTS=${1:-300}
CONCURRENT=${2:-20}
URL="http://localhost/api/load-test?iterations=500000"

echo "======================================================="
echo "  LinkLab K8s Load Test"
echo "======================================================="
echo "  Target     : $URL"
echo "  Requests   : $REQUESTS"
echo "  Concurrent : $CONCURRENT"
echo ""
echo "  Watch HPA:  kubectl get hpa -n linklab -w"
echo "  Watch pods: kubectl get pods -n linklab -w"
echo ""
echo "  Sending load... (Ctrl+C to stop)"
echo "======================================================="

# Use xargs for portable concurrent requests (works on Mac and Linux)
seq $REQUESTS | xargs -P $CONCURRENT -I{} curl -s -o /dev/null -w "." "$URL"
echo ""
echo "Done. Watch HPA scale down over the next few minutes."
