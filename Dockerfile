FROM eclipse-temurin:21.0.13.1_2-jdk-jammy

# Update the APT cache
RUN apt-get update \
    && apt-get upgrade -y

# Explicitly upgrade perl-base and verify it is at least the version fixing
# CVE-2026-57433, CVE-2026-13221, and CVE-2026-12087 (SEAB-7756). apt-get
# upgrade above already pulls the latest available perl-base, but this fails
# the build loudly if a cached/older archive would otherwise leave a
# vulnerable version in place instead of silently shipping it.
RUN apt-get update \
    && apt-get install -y --only-upgrade perl-base \
    && apt-get clean \
    && rm -rf /var/lib/apt/lists/* \
    && dpkg --compare-versions "$(dpkg-query -W -f='${Version}' perl-base)" ge 5.34.0-3ubuntu1.8

# Explicitly upgrade libgnutls30 and verify it is at least the version fixing
# CVE-2026-42010 and CVE-2026-33845 (SEAB-7616). apt-get upgrade above
# already pulls the latest available libgnutls30, but this fails the build
# loudly if a cached/older archive would otherwise leave a vulnerable
# version in place instead of silently shipping it.
RUN apt-get update \
    && apt-get install -y --only-upgrade libgnutls30 \
    && apt-get clean \
    && rm -rf /var/lib/apt/lists/* \
    && dpkg --compare-versions "$(dpkg-query -W -f='${Version}' libgnutls30)" ge 3.7.3-4ubuntu1.9

# Copy the jar not ending in 's', to make sure we get don't get the one ending in 'sources'
COPY dockstore-webservice/target/dockstore-webservice*[^s].jar /home

RUN mkdir /dockstore_logs && chmod a+rx /dockstore_logs

# Include galaxy language plugin
ARG galaxy_plugin_version=0.0.8
RUN apt-get install -y wget
RUN mkdir -p /root/.dockstore/language-plugins
RUN wget -P /root/.dockstore/language-plugins https://artifacts.oicr.on.ca/artifactory/collab-release/com/github/galaxyproject/dockstore-galaxy-interface/dockstore-galaxy-interface/${galaxy_plugin_version}/dockstore-galaxy-interface-${galaxy_plugin_version}.jar

# Include snakemake language plugin
ARG snakemake_plugin_version=0.0.5
RUN wget -P /root/.dockstore/language-plugins https://artifacts.oicr.on.ca/artifactory/collab-release/io/dockstore/snakemake-language-interface/${snakemake_plugin_version}/snakemake-language-interface-${snakemake_plugin_version}.jar


# Wipe them out, all of them, to reduce CVEs
RUN apt-get purge -y -- \
    *python* \
    wget \
    bzip2 \
    fonts-dejavu-core \
    fontconfig* \
    binutils* \
    cpio \
    *ssh* \
    && \
    apt-get -y autoremove

# healthcheck relies on curl, curl relies on part of ssh
# Install aide, file integrity verification
# Also verify curl and libcurl4 are at least the version fixing the curl CVEs in
# SEAB-6991 and SEAB-7778 (latest: CVE-2026-92388 and CVE-2026-86414). This fails
# the build loudly if a cached/older archive would otherwise leave a vulnerable
# version in place instead of silently shipping it.
RUN apt update && \
     apt install curl cron aide aide-common -y --no-install-recommends && \
     dpkg --compare-versions "$(dpkg-query -W -f='${Version}' curl)" ge 7.81.0-1ubuntu1.30 && \
     dpkg --compare-versions "$(dpkg-query -W -f='${Version}' libcurl4)" ge 7.81.0-1ubuntu1.30 && \
     aideinit && \
     apt-get clean && \
     rm -rf /var/lib/apt/lists/*
# update-aide.conf moves https://serverfault.com/questions/1111551/update-aide-conf-command-not-found
RUN aide --config /etc/aide/aide.conf --init
# Ignore these directories
RUN printf "\n!/var/log\n!/tmp/\n!/var/lib\n!/etc/aide\n" >> /etc/aide/aide.conf
# Add a script to send daily reports to dockstore-security lambda
RUN echo "#!/bin/bash\nset -e\n\nset -C\necho \""{\\\"aide-report\\\": {\\\"hostname\\\": \\\"\$\(hostname\)\\\", \\\"report\\\": \\\"\$\(aide -c /etc/aide/aide.conf -u\; cp /var/lib/aide/aide.db.new /var/lib/aide/aide.db\)\\\"}}"\" | curl -X POST https://api.dockstore-security.org/csp-report --data-binary @-" > /etc/cron.daily/aide
RUN chmod a+x /etc/cron.daily/aide
RUN rm /etc/cron.daily/apt-compat /etc/cron.daily/dpkg
RUN aide -c /etc/aide/aide.conf --update || true
RUN cp /var/lib/aide/aide.db.new /var/lib/aide/aide.db

CMD ["/home/init_webservice.sh"]

