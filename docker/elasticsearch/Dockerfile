FROM docker.elastic.co/elasticsearch/elasticsearch:9.1.4

RUN bin/elasticsearch-plugin install --batch https://get.infini.cloud/elasticsearch/analysis-ik/9.1.4

RUN mkdir -p config/analysis-ik
COPY IKAnalyzer.cfg.xml config/analysis-ik/IKAnalyzer.cfg.xml
