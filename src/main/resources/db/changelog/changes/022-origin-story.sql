--liquibase formatted sql
--changeset fz-team:022-origin-story
ALTER TABLE "user".users
  ADD COLUMN onboarding_version integer NOT NULL DEFAULT 1,
  ADD COLUMN onboarding_consent_at timestamptz,
  ADD COLUMN onboarding_celebrated boolean NOT NULL DEFAULT false;
