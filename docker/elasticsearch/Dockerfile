FROM elasticsearch:8.11.0

ARG IK_PLUGIN_URL=https://get.infini.cloud/elasticsearch/analysis-ik/8.11.0

RUN bin/elasticsearch-plugin install --batch "${IK_PLUGIN_URL}" \
    || bin/elasticsearch-plugin install --batch "https://release.infinilabs.com/analysis-ik/stable/elasticsearch-analysis-ik-8.11.0.zip"
