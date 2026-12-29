--liquibase formatted sql
--changeset fz-team:023-repair-onboarding-columns

ALTER TABLE "user".users
  ADD COLUMN IF NOT EXISTS onboarding_version integer NOT NULL DEFAULT 1,
  ADD COLUMN IF NOT EXISTS onboarding_consent_at timestamptz,
  ADD COLUMN IF NOT EXISTS onboarding_celebrated boolean NOT NULL DEFAULT false;
