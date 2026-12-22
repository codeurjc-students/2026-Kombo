package es.urjc.kombo.e2e;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;

// A real Chrome browser: the administrator manages the inventory of ingredients. Every run creates and deletes its
// own ingredient, and the stock changed is put back, so the tests can be repeated against the same database.
class InventoryE2E extends E2ETestSupport {

    @Test
    void theAdministratorAddsChangesAndDeletesAnIngredient() {
        String name = "Cebolla UI " + System.currentTimeMillis();
        logIn("admin@kombo.com", "admin");
        waitForSession();
        driver.get(BASE_URL + "/admin/ingredients");

        click(By.linkText("Añadir ingrediente"));
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("ingredient-name"))).sendKeys(name);
        replaceText(By.id("ingredient-unit"), "g");
        replaceText(By.id("ingredient-stock"), "500");
        replaceText(By.id("ingredient-alert-limit"), "100");
        replaceText(By.id("ingredient-unit-cost"), "0.0025");
        click(By.xpath("//form//button[normalize-space()='Añadir ingrediente']"));
        wait.until(ExpectedConditions.textToBePresentInElementLocated(By.tagName("body"),
                "Se ha añadido " + name + " al inventario."));

        // Below the alert limit the row is orange
        assertThat(row(name).getDomProperty("className")).doesNotContain("stock-low");
        replaceText(stockBox(name), "40");
        click(By.xpath(rowXpath(name) + "//button[normalize-space()='Guardar']"));
        wait.until(ExpectedConditions.attributeContains(By.xpath(rowXpath(name)), "class", "stock-low"));

        click(By.xpath(rowXpath(name) + "//a[normalize-space()='Modificar']"));
        replaceText(By.id("ingredient-alert-limit"), "10");
        click(By.xpath("//button[normalize-space()='Guardar cambios']"));
        wait.until(ExpectedConditions.textToBePresentInElementLocated(By.tagName("body"),
                "Se ha modificado " + name + "."));
        assertThat(row(name).getDomProperty("className")).doesNotContain("stock-low");

        click(By.xpath(rowXpath(name) + "//button[normalize-space()='Eliminar']"));
        click(By.xpath("//div[@role='dialog']//button[normalize-space()='Sí, eliminar']"));
        wait.until(ExpectedConditions.textToBePresentInElementLocated(By.tagName("body"),
                "Se ha eliminado " + name + "."));
        assertThat(driver.findElements(By.xpath(rowXpath(name)))).isEmpty();
    }

    // As in the inventory of the employees, the ingredients that need stock come first and the switch leaves only those
    @Test
    void theAdministratorSeesTheIngredientsThatNeedStockFirstAndFiltersThem() {
        logIn("admin@kombo.com", "admin");
        waitForSession();
        driver.get(BASE_URL + "/admin/ingredients");

        // Bacon is below its alert limit in the sample data
        assertThat(row("Bacon").getDomProperty("className")).contains("stock-low");
        assertThat(driver.findElement(By.cssSelector("tbody tr:first-child")).getDomProperty("className"))
                .containsAnyOf("stock-low", "stock-out");

        click(By.id("low-stock-only"));
        wait.until(ExpectedConditions.invisibilityOfElementLocated(By.xpath(rowXpath("Pan de hamburguesa"))));
        assertThat(driver.findElements(By.cssSelector("tbody tr"))).allSatisfy(
                tableRow -> assertThat(tableRow.getDomProperty("className")).containsAnyOf("stock-low", "stock-out"));
        assertThat(row("Bacon").isDisplayed()).isTrue();
    }

    // Without water bottles the water leaves the menu; it comes back when the stock is written again
    @Test
    void aProductWithoutStockLeavesTheMenuUntilThereIsStockAgain() {
        String bottles = "Botella de agua";
        logIn("admin@kombo.com", "admin");
        waitForSession();
        driver.get(BASE_URL + "/admin/ingredients");
        String stock = wait.until(ExpectedConditions.visibilityOfElementLocated(stockBox(bottles)))
                .getAttribute("value");

        try {
            saveStock(bottles, "0");
            wait.until(ExpectedConditions.textToBePresentInElementLocated(By.xpath(rowXpath(bottles)), "Agotado"));
            assertThat(menuHasWater()).isFalse();
        } finally {
            driver.get(BASE_URL + "/admin/ingredients");
            saveStock(bottles, stock);
        }
        assertThat(menuHasWater()).isTrue();
    }

    private void saveStock(String ingredient, String stock) {
        replaceText(stockBox(ingredient), stock);
        click(By.xpath(rowXpath(ingredient) + "//button[normalize-space()='Guardar']"));
        wait.until(ExpectedConditions.textToBePresentInElementLocated(By.tagName("body"),
                "Stock de " + ingredient + " actualizado: " + stock));
    }

    // The drinks of the menu (the orange soda is always there) include the water
    private boolean menuHasWater() {
        driver.get(BASE_URL + "/");
        click(By.xpath("//button[contains(@class, 'category-pill') and normalize-space()='Bebidas']"));
        wait.until(ExpectedConditions.attributeToBe(
                By.xpath("//button[contains(@class, 'category-pill') and normalize-space()='Bebidas']"),
                "aria-pressed", "true"));
        wait.until(ExpectedConditions.invisibilityOfElementLocated(By.xpath("//main//h3[normalize-space()='"
                + "Patatas fritas']")));
        wait.until(ExpectedConditions.textToBePresentInElementLocated(By.tagName("main"), "Refresco de naranja"));
        return !driver.findElements(By.xpath("//main//h3[normalize-space()='Agua']")).isEmpty();
    }

    private void replaceText(By locator, String text) {
        WebElement input = wait.until(ExpectedConditions.visibilityOfElementLocated(locator));
        input.clear();
        input.sendKeys(text);
    }

    private WebElement row(String name) {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(By.xpath(rowXpath(name))));
    }

    private static By stockBox(String name) {
        return By.xpath(rowXpath(name) + "//input");
    }

    private static String rowXpath(String name) {
        return "//tr[td/span[normalize-space()='" + name + "']]";
    }
}
