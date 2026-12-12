-- Approved migration: add a persistent visibility flag for products.
-- Existing rows are assigned 0 (visible); no existing product data is removed.

IF COL_LENGTH(N'dbo.products', N'is_hidden') IS NULL
BEGIN
    ALTER TABLE [dbo].[products]
        ADD [is_hidden] BIT NOT NULL
            CONSTRAINT [DF_products_is_hidden] DEFAULT (0) WITH VALUES;
END;
GO
