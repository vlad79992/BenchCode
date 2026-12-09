FROM certbot/certbot:latest

RUN apk add --no-cache openssl
COPY certbot-entrypoint.sh /usr/local/bin/benchcode-certbot
RUN sed -i 's/\r$//' /usr/local/bin/benchcode-certbot \
    && chmod 0755 /usr/local/bin/benchcode-certbot

ENTRYPOINT ["/usr/local/bin/benchcode-certbot"]
