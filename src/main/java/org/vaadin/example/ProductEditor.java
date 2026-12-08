package org.vaadin.example;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.BigDecimalField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.binder.Binder;

import java.util.function.BiConsumer;
import java.util.function.Consumer;

public class ProductEditor extends VerticalLayout {

    private final H2 editorTitle = new H2();
    private final TextField sku = new TextField("SKU");
    private final TextField name = new TextField("Name");
    private final ComboBox<Category> category = new ComboBox<>("Category");
    private final BigDecimalField price = new BigDecimalField("Price");
    private final Binder<ProductDto> binder = new Binder<>(ProductDto.class);
    private final Button delete = new Button("Delete");
    private final BiConsumer<Boolean, ProductDto> onSave;
    private ProductDto editing;
    private String editingSku;
    private boolean creating;

    public ProductEditor(BiConsumer<Boolean, ProductDto> onSave, Runnable onCancel,
                         Consumer<ProductDto> onDelete) {
        this.onSave = onSave;
        setId("catalog-editor");
        addClassName("catalog-editor");
        setWidth("320px");
        setVisible(false);
        sku.setId("catalog-sku");
        name.setId("catalog-name");
        category.setId("catalog-category");
        category.setItems(Category.values());
        price.setId("catalog-price");
        sku.setWidthFull();
        name.setWidthFull();
        category.setWidthFull();
        price.setWidthFull();

        binder.forField(sku).asRequired("SKU is required")
                .withValidator(value -> !value.isBlank(), "SKU is required")
                .bind(ProductDto::getSku, ProductDto::setSku);
        binder.forField(name).asRequired("Name is required")
                .withValidator(value -> !value.isBlank(), "Name is required")
                .bind(ProductDto::getName, ProductDto::setName);
        binder.forField(category).asRequired("Category is required")
                .bind(ProductDto::getCategory, ProductDto::setCategory);
        binder.forField(price).asRequired("Price is required")
                .withValidator(value -> value != null && value.signum() >= 0
                        && value.stripTrailingZeros().scale() <= 2,
                        "Price must be non-negative and have at most two decimal places")
                .bind(ProductDto::getPrice, ProductDto::setPrice);

        Button save = new Button("Save", event -> save());
        save.setId("catalog-save");
        save.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        Button cancel = new Button("Cancel", event -> onCancel.run());
        cancel.setId("catalog-cancel");
        delete.setId("catalog-delete");
        delete.addThemeVariants(ButtonVariant.LUMO_ERROR);
        delete.addClickListener(event -> {
            if (editing != null && !creating) {
                onDelete.accept(editing);
            }
        });
        HorizontalLayout actions = new HorizontalLayout(save, cancel, delete);
        actions.addClassName("catalog-editor-actions");
        actions.getStyle().set("flex-wrap", "wrap");
        add(editorTitle, sku, name, category, price, actions);
    }

    public void openCreate() {
        open(new ProductDto(), true);
    }

    public void openEdit(ProductDto product) {
        open(product, false);
    }

    private void open(ProductDto product, boolean isNew) {
        editing = product;
        editingSku = product.getSku();
        creating = isNew;
        editorTitle.setText(isNew ? "Add product" : "Edit product");
        sku.setReadOnly(!isNew);
        delete.setVisible(!isNew);
        binder.readBean(product);
        setVisible(true);
    }

    public void close() {
        editing = null;
        editingSku = null;
        setVisible(false);
    }

    public void showSkuError(String message) {
        sku.setInvalid(true);
        sku.setErrorMessage(message);
    }

    private void save() {
        if (editing == null) {
            return;
        }
        ProductDto candidate = new ProductDto();
        if (!binder.writeBeanIfValid(candidate)) {
            return;
        }
        if (!creating) {
            candidate.setSku(editingSku);
        }
        onSave.accept(creating, candidate);
    }
}