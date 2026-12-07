# Supabase TLS root certificate

`supabase-ca.crt` is a public CA certificate, not a credential. It was downloaded from the certificate link in Supabase's official documentation:

- Documentation: https://supabase.com/docs/guides/integrations/build-a-supabase-oauth-integration/database-token-access-for-trusted-partners
- Certificate: https://supabase-downloads.s3-ap-southeast-1.amazonaws.com/prod/ssl/prod-ca-2021.crt
- Subject: Supabase Root 2021 CA, Supabase Inc.
- Certificate SHA-256 fingerprint: `807025AD50D4ED219D2C9C7D299C004F824EB00CF7F65AFEF607D07B72E6CAFA`.
- Valid until 26 April 2031.

Set `DATABASE_SSL_ROOT_CERT=database/supabase-ca.crt` for the Supabase JDBC connection. The driver uses this certificate only for its PostgreSQL connection and retains `sslmode=verify-full`, including hostname verification. It does not modify Windows, the system trust store or Java's global CA store. Other PostgreSQL installations can leave this variable unset to use Java's trust store.
