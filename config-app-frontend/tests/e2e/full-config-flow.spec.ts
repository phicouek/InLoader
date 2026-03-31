import { test, expect } from '@playwright/test';

const BASE_URL = process.env.BASE_URL || 'http://localhost:5173';

test.describe('Full Configuration Flow', () => {
  test.beforeEach(async ({ page }) => {
    await page.goto(BASE_URL);
  });

  test('should complete full configuration workflow', async ({ page }) => {
    // Step 1: Create partner
    await page.goto(`${BASE_URL}/partners`);
    await page.click('text=+ New Partner');
    await page.fill('input[type="text"]:first-of-type', 'E2E-PARTNER');
    await page.fill('input[type="text"]:nth-of-type(2)', 'E2E Test Partner');
    await page.click('button:has-text("Save")');
    await expect(page.locator('text=E2E-PARTNER')).toBeVisible();

    // Step 2: Create product
    await page.goto(`${BASE_URL}/products`);
    await page.click('text=+ New Product');
    await page.fill('input[type="text"]:first-of-type', 'E2E-PRODUCT');
    await page.fill('input[type="text"]:nth-of-type(2)', 'E2E Test Product');
    await page.click('button:has-text("Save")');
    await expect(page.locator('text=E2E-PRODUCT')).toBeVisible();

    // Step 3: Create parameter
    await page.goto(`${BASE_URL}/parameters`);
    await page.click('text=+ New Parameter');
    await page.fill('input[type="text"]:first-of-type', 'E2E_AGE');
    await page.fill('input[type="text"]:nth-of-type(2)', 'Age');
    await page.selectOption('select', 'NUMERIC');
    await page.click('button:has-text("Save")');
    await expect(page.locator('text=E2E_AGE')).toBeVisible();

    // Step 4: Navigate to product detail and link parameter
    await page.goto(`${BASE_URL}/products`);
    await page.click('text=E2E-PRODUCT');
    await page.click('text=Link Parameter');
    await page.click('button:has-text("Link")');
    await expect(page.locator('text=E2E_AGE')).toBeVisible();

    // Step 5: Create rule with conditions and outcome
    const productRow = page.locator('tr:has-text("E2E-PRODUCT")');
    const productId = await productRow.getAttribute('data-id');
    await page.goto(`${BASE_URL}/products/${productId}/rules/new`);
    await page.fill('input[type="text"]', 'E2E Test Rule');
    await page.fill('input[type="number"]', '1');

    // Submit rule
    await page.click('button:has-text("Create")');
    await expect(page.locator('text=E2E Test Rule')).toBeVisible();

    // Step 6: View overview
    await page.click('text=Overview');
    await expect(page.locator('h1:has-text("Rule Overview")')).toBeVisible();
    // Should show missing outcome warning
    await expect(page.locator('text=Missing Outcomes')).toBeVisible();

    // Step 7: View version history
    await page.goBack();
    await page.click('text=History');
    await expect(page.locator('h1:has-text("Version History")')).toBeVisible();
    await expect(page.locator('text=CREATE')).toBeVisible();
  });
});
