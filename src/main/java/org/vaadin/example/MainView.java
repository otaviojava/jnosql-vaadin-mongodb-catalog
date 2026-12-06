package org.vaadin.example;

import com.vaadin.cdi.annotation.CdiComponent;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.confirmdialog.ConfirmDialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.BigDecimalField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.binder.Binder;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.Route;
import jakarta.annotation.PostConstruct;
import jakarta.inject.Inject;

import java.util.List;
import java.util.NoSuchElementException;

@Route("")
@CdiComponent
public class MainView extends VerticalLayout {

    @Inject
    private ProductService productService;

    private final Grid<ProductDto> grid = new Grid<>(ProductDto.class, false);
    private final TextField search = new TextField("Find by SKU");
    private final ComboBox<Category> categoryFilter = new ComboBox<>("Category");
    private final VerticalLayout editor = new VerticalLayout();
    private final H2 editorTitle = new H2();
    private final TextField sku = new TextField("SKU");
    private final TextField name = new TextField("Name");
    private final ComboBox<Category> category = new ComboBox<>("Category");
    private final BigDecimalField price = new BigDecimalField("Price");
    private final Binder<ProductDto> binder = new Binder<>(ProductDto.class);
    private final Button delete = new Button("Delete");
    private final Span emptyState = new Span();
    private ProductDto editing;
    private boolean creating;

    @PostConstruct
    public void init() {
        setId("catalog-view");
        addClassName("catalog-view");
        setSizeFull();

        search.setId("catalog-search");
        search.setClearButtonVisible(true);
        search.setValueChangeMode(ValueChangeMode.EAGER);
        search.addValueChangeListener(event -> applyFilters());
        categoryFilter.setId("catalog-category-filter");
        categoryFilter.setItems(Category.values());
        categoryFilter.setPlaceholder("All categories");
        categoryFilter.setClearButtonVisible(true);
        categoryFilter.addValueChangeListener(event -> applyFilters());
        Button add = new Button("Add product", event -> {
            grid.deselectAll();
            edit(new ProductDto(), true);
        });
        add.setId("catalog-add");
        add.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        HorizontalLayout filters = new HorizontalLayout(search, categoryFilter, add);
        filters.addClassName("catalog-filters");
        filters.setAlignItems(Alignment.BASELINE);
        filters.getStyle().set("flex-wrap", "wrap");

        grid.setId("catalog-grid");
        grid.addClassName("catalog-grid");
        grid.addColumn(ProductDto::getSku).setHeader("SKU").setSortable(true);
        grid.addColumn(ProductDto::getName).setHeader("Name").setSortable(true);
        grid.addColumn(ProductDto::getCategory).setHeader("Category").setSortable(true);
        grid.addColumn(product -> product.getPrice() == null ? "" :
                String.format(java.util.Locale.GERMANY, "%.2f €", product.getPrice()))
                .setHeader("Price");
        grid.addComponentColumn(product -> {
            Button editButton = new Button("Edit", event -> edit(product, false));
            editButton.addClassName("catalog-row-edit");
            editButton.getElement().setAttribute("aria-label", "Edit " + product.getSku());
            Button deleteButton = new Button("Delete", event -> confirmDelete(product));
            deleteButton.addClassName("catalog-row-delete");
            deleteButton.addThemeVariants(ButtonVariant.LUMO_ERROR);
            deleteButton.getElement().setAttribute("aria-label", "Delete " + product.getSku());
            HorizontalLayout actions = new HorizontalLayout(editButton, deleteButton);
            actions.addClassName("catalog-row-actions");
            return actions;
        }).setHeader("Actions");
        grid.setSizeFull();
        grid.asSingleSelect().addValueChangeListener(event -> {
            if (event.getValue() != null) {
                edit(event.getValue(), false);
            }
        });

        configureEditor();
        emptyState.setId("catalog-empty-state");
        emptyState.addClassName("catalog-empty-state");
        VerticalLayout results = new VerticalLayout(grid, emptyState);
        results.addClassName("catalog-results");
        results.setSizeFull();
        results.setPadding(false);
        results.expand(grid);
        HorizontalLayout content = new HorizontalLayout(results, editor);
        content.addClassName("catalog-content");
        content.setSizeFull();
        content.setFlexGrow(1, results);
        add(new H1("Product catalog"), filters, content);
        expand(content);
        refresh();
    }

    private void configureEditor() {
        editor.setId("catalog-editor");
        editor.addClassName("catalog-editor");
        editor.setWidth("320px");
        editor.setVisible(false);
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
        Button cancel = new Button("Cancel", event -> closeEditor());
        cancel.setId("catalog-cancel");
        delete.setId("catalog-delete");
        delete.addThemeVariants(ButtonVariant.LUMO_ERROR);
        delete.addClickListener(event -> {
            if (editing != null && !creating) {
                confirmDelete(editing);
            }
        });
        HorizontalLayout actions = new HorizontalLayout(save, cancel, delete);
        actions.addClassName("catalog-editor-actions");
        actions.getStyle().set("flex-wrap", "wrap");
        editor.add(editorTitle, sku, name, category, price, actions);
    }

    private void edit(ProductDto product, boolean isNew) {
        editing = product;
        creating = isNew;
        editorTitle.setText(isNew ? "Add product" : "Edit product");
        sku.setReadOnly(!isNew);
        delete.setVisible(!isNew);
        binder.readBean(product);
        editor.setVisible(true);
    }

    private void closeEditor() {
        editing = null;
        editor.setVisible(false);
        grid.deselectAll();
    }

    private void save() {
        if (editing == null) {
            return;
        }
        ProductDto candidate = new ProductDto();
        if (!binder.writeBeanIfValid(candidate)) {
            return;
        }
        try {
            if (creating) {
                if (productService.findBySku(candidate.getSku()).isPresent()) {
                    sku.setInvalid(true);
                    sku.setErrorMessage("A product with this SKU already exists");
                    return;
                }
                productService.create(candidate);
            } else {
                candidate.setSku(editing.getSku());
                productService.update(candidate);
            }
            closeEditor();
            refresh();
            Notification.show("Product saved");
        } catch (NoSuchElementException exception) {
            showError("Product no longer exists. Refresh the catalog and try again.");
        } catch (IllegalArgumentException | NullPointerException exception) {
            showError("Check the product details: " + exception.getMessage());
        } catch (RuntimeException exception) {
            showError("Could not save product. Check the database connection and try again.");
        }
    }

    private void confirmDelete(ProductDto product) {
        String productSku = product.getSku();
        ConfirmDialog dialog = new ConfirmDialog();
        dialog.setId("catalog-delete-confirmation");
        dialog.setHeader("Delete product?");
        dialog.setText("Delete product " + productSku + "?");
        dialog.setCancelable(true);
        dialog.setConfirmText("Delete");
        dialog.setConfirmButtonTheme("error primary");
        dialog.addConfirmListener(event -> {
            try {
                if (productService.findBySku(productSku).isEmpty()) {
                    showError("Product no longer exists. Refresh the catalog and try again.");
                    refresh();
                    return;
                }
                productService.delete(productSku);
                if (editing != null && !creating && productSku.equals(editing.getSku())) {
                    closeEditor();
                }
                refresh();
                Notification.show("Product deleted");
            } catch (RuntimeException exception) {
                showError("Could not delete product. Check the database connection and try again.");
            }
        });
        dialog.open();
    }

    private void refresh() {
        applyFilters();
    }

    private void applyFilters() {
        String query = search.getValue().strip();
        Category selected = categoryFilter.getValue();
        try {
            List<ProductDto> products = query.isBlank()
                    ? (selected == null ? productService.listProducts() : productService.listByCategory(selected))
                    : productService.findBySku(query)
                            .filter(product -> selected == null || product.getCategory() == selected)
                            .stream().toList();
            grid.setItems(products);
            emptyState.setText(query.isBlank() ? "No products found. Add a product or change the category."
                    : "No product found for this SKU and category. Check the SKU or change the category.");
            emptyState.setVisible(products.isEmpty());
        } catch (RuntimeException exception) {
            grid.setItems(List.of());
            emptyState.setText("Products could not be loaded. Check the database connection and try again.");
            emptyState.setVisible(true);
            showError("Could not load products. Check the database connection and try again.");
        }
    }

    private void showError(String message) {
        Notification notification = Notification.show(message);
        notification.setId("catalog-error");
        notification.addThemeVariants(NotificationVariant.LUMO_ERROR);
    }
}
