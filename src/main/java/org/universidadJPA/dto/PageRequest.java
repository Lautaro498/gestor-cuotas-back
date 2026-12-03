package org.universidadJPA.dto;

public class PageRequest {

    public static final int DEFAULT_PAGE = 1;
    public static final int DEFAULT_SIZE = 20;
    public static final int MAX_SIZE = 100;

    private final int page;
    private final int size;

    public PageRequest(int page, int size) {
        if (page < 1) {
            throw new IllegalArgumentException("El numero de pagina (page) debe ser mayor o igual a 1.");
        }
        if (size < 1 || size > MAX_SIZE) {
            throw new IllegalArgumentException("El tamaño de pagina (size) debe estar entre 1 y " + MAX_SIZE + ".");
        }
        this.page = page;
        this.size = size;
    }

    public int getPage() { return page; }
    public int getSize() { return size; }
    public int getOffset() { return (page - 1) * size; }
}