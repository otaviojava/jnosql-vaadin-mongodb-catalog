package org.vaadin.example;

import com.vaadin.flow.component.button.testbench.ButtonElement;
import com.vaadin.flow.component.combobox.testbench.ComboBoxElement;
import com.vaadin.flow.component.confirmdialog.testbench.ConfirmDialogElement;
import com.vaadin.flow.component.grid.testbench.GridElement;
import com.vaadin.flow.component.textfield.testbench.BigDecimalFieldElement;
import com.vaadin.flow.component.textfield.testbench.TextFieldElement;
import org.junit.After;
import org.junit.Assert;
import org.junit.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class MainViewIT extends AbstractViewTest {

    private final String prefix = "IT-" + UUID.randomUUID();
    private final List<String> skus = new ArrayList<>();

    @After
    public void cleanUpProducts() {
        if (getDriver() == null || skus.isEmpty()) {
            return;
        }
        getDriver().navigate().refresh();
        for (String sku : skus) {
            search(sku);
            if (grid().getRowCount() > 0) {
                Assert.assertEquals(sku, grid().getCell(0, 0).getText());
                grid().select(0);
                button("catalog-delete").click();
                confirmation().getConfirmButton().click();
                waitForRows(0);
            }
        }
    }

    @Test
    public void createEditAndDeleteProduct() {
        String sku = newSku("crud");
        create(sku, "Original keyboard", "KEYBOARD", "12.50");
        search(sku);
        waitForRows(1);
        Assert.assertEquals("Original keyboard", grid().getCell(0, 1).getText());
        grid().getCell(0, 4).findElement(By.className("catalog-row-edit")).click();
        field("catalog-name").setValue("Discarded edit");
        $(BigDecimalFieldElement.class).id("catalog-price").setValue("99.00");
        button("catalog-cancel").click();
        waitForEditorClosed();
        getDriver().navigate().refresh();
        search(sku);
        waitForRows(1);
        Assert.assertEquals("Original keyboard", grid().getCell(0, 1).getText());
        Assert.assertEquals("12,50 €", grid().getCell(0, 3).getText());
        grid().getCell(0, 4).findElement(By.className("catalog-row-edit")).click();
        Assert.assertNotNull(field("catalog-sku").getAttribute("readonly"));
        field("catalog-name").setValue("Updated keyboard");
        $(BigDecimalFieldElement.class).id("catalog-price").setValue("19.95");
        button("catalog-save").click();
        waitForEditorClosed();
        Assert.assertEquals("Updated keyboard", grid().getCell(0, 1).getText());

        getDriver().navigate().refresh();
        search(sku);
        waitForRows(1);
        Assert.assertEquals("Updated keyboard", grid().getCell(0, 1).getText());
        Assert.assertEquals("19,95 €", grid().getCell(0, 3).getText());
        grid().getCell(0, 4).findElement(By.className("catalog-row-delete")).click();
        Assert.assertEquals("Delete product " + sku + "?", confirmation().getMessageText());
        confirmation().getCancelButton().click();
        waitForRows(1);
        grid().getCell(0, 4).findElement(By.className("catalog-row-delete")).click();
        Assert.assertEquals("Delete product " + sku + "?", confirmation().getMessageText());
        confirmation().getConfirmButton().click();
        waitForRows(0);
    }

    @Test
    public void filtersCombineSearchAndCategory() {
        String keyboard = newSku("keyboard");
        String mouse = newSku("mouse");
        create(keyboard, prefix + " Alpha", "KEYBOARD", "10.00");
        create(mouse, prefix + " Beta", "MOUSE", "20.00");
        search(prefix);
        waitForRows(0);
        search(keyboard);
        waitForRows(1);
        Assert.assertEquals(keyboard, grid().getCell(0, 0).getText());
        $(ComboBoxElement.class).id("catalog-category-filter").selectByText("KEYBOARD");
        waitForRows(1);
        Assert.assertEquals(keyboard, grid().getCell(0, 0).getText());
        $(ComboBoxElement.class).id("catalog-category-filter").selectByText("MOUSE");
        waitForRows(0);
        search(mouse);
        waitForRows(1);
        Assert.assertEquals(mouse, grid().getCell(0, 0).getText());
        search("");
        waitForCategoryItem("MOUSE", mouse);
        $(ComboBoxElement.class).id("catalog-category-filter").selectByText("KEYBOARD");
        waitForCategoryItem("KEYBOARD", keyboard);
        $(ComboBoxElement.class).id("catalog-category-filter").clear();
        waitForItem(keyboard);
        waitForItem(mouse);
    }

    @Test
    public void validationDuplicateAndCancelDoNotCreateProducts() {
        String sku = newSku("validation");
        button("catalog-add").click();
        button("catalog-save").click();
        Assert.assertTrue(field("catalog-sku").isInvalid());
        Assert.assertTrue(field("catalog-name").isInvalid());
        Assert.assertTrue($(ComboBoxElement.class).id("catalog-category").isInvalid());
        Assert.assertTrue($(BigDecimalFieldElement.class).id("catalog-price").isInvalid());
        field("catalog-sku").setValue(sku);
        field("catalog-name").setValue("Valid product");
        $(ComboBoxElement.class).id("catalog-category").selectByText("MONITOR");
        $(BigDecimalFieldElement.class).id("catalog-price").setValue("-1");
        button("catalog-save").click();
        Assert.assertTrue($(BigDecimalFieldElement.class).id("catalog-price").isInvalid());
        button("catalog-cancel").click();
        search(sku);
        waitForRows(0);

        create(sku, "Valid product", "MONITOR", "1.00");
        createAttempt(sku, "Duplicate product", "MOUSE", "2.00");
        Assert.assertTrue(field("catalog-sku").isInvalid());
        Assert.assertEquals("A product with this SKU already exists", field("catalog-sku").getErrorMessage());
        button("catalog-cancel").click();
        search(sku);
        waitForRows(1);
        Assert.assertEquals("Valid product", grid().getCell(0, 1).getText());
    }

    private String newSku(String suffix) {
        String sku = prefix + "-" + suffix;
        skus.add(sku);
        return sku;
    }

    private void create(String sku, String name, String category, String price) {
        createAttempt(sku, name, category, price);
        waitForEditorClosed();
    }

    private void waitForEditorClosed() {
        new WebDriverWait(getDriver(), Duration.ofSeconds(10)).until(driver ->
                driver.findElements(By.id("catalog-editor")).stream().noneMatch(element -> element.isDisplayed()));
    }

    private void createAttempt(String sku, String name, String category, String price) {
        button("catalog-add").click();
        field("catalog-sku").setValue(sku);
        field("catalog-name").setValue(name);
        $(ComboBoxElement.class).id("catalog-category").selectByText(category);
        $(BigDecimalFieldElement.class).id("catalog-price").setValue(price);
        button("catalog-save").click();
    }

    private void search(String value) {
        field("catalog-search").setValue(value);
    }

    private void waitForRows(int count) {
        new WebDriverWait(getDriver(), Duration.ofSeconds(10)).until(driver -> grid().getRowCount() == count);
    }

    private void waitForItem(String sku) {
        new WebDriverWait(getDriver(), Duration.ofSeconds(10)).until(driver -> containsSku(sku));
    }

    private void waitForCategoryItem(String category, String sku) {
        waitForItem(sku);
        for (int row = 0; row < grid().getRowCount(); row++) {
            grid().scrollToRow(row);
            Assert.assertEquals(category, grid().getCell(row, 2).getText());
        }
    }

    private boolean containsSku(String sku) {
        for (int row = 0; row < grid().getRowCount(); row++) {
            grid().scrollToRow(row);
            if (sku.equals(grid().getCell(row, 0).getText())) {
                return true;
            }
        }
        return false;
    }

    private GridElement grid() {
        return $(GridElement.class).id("catalog-grid");
    }

    private TextFieldElement field(String id) {
        return $(TextFieldElement.class).id(id);
    }

    private ButtonElement button(String id) {
        return $(ButtonElement.class).id(id);
    }

    private ConfirmDialogElement confirmation() {
        return $(ConfirmDialogElement.class).id("catalog-delete-confirmation");
    }
}
