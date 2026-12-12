-- User-reviewed and approved; user confirmed applying this migration.
-- Adds nullable Cloudinary metadata columns without changing existing user rows.

IF COL_LENGTH(N'dbo.users', N'avatar_url') IS NULL
BEGIN
    ALTER TABLE [dbo].[users]
        ADD [avatar_url] NVARCHAR(1000) NULL;
END;
GO

IF COL_LENGTH(N'dbo.users', N'avatar_public_id') IS NULL
BEGIN
    ALTER TABLE [dbo].[users]
        ADD [avatar_public_id] NVARCHAR(255) NULL;
END;
GO
