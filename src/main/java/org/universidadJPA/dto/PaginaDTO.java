package org.universidadJPA.dto;

import com.google.gson.annotations.Expose;

import java.util.List;
import java.util.function.Function;

public class PaginaDTO<T> {

    @Expose
    private List<T> data;

    @Expose
    private int page;

    @Expose
    private int size;

    @Expose
    private long totalElements;

    @Expose
    private int totalPages;

    public PaginaDTO(List<T> data, int page, int size, long totalElements) {
        this.data = data;
        this.page = page;
        this.size = size;
        this.totalElements = totalElements;
        this.totalPages = (size > 0) ? (int) Math.ceil((double) totalElements / size) : 0;
    }

    public <R> PaginaDTO<R> map(Function<T, R> mapper) {
        List<R> mapped = this.data.stream().map(mapper).toList();
        return new PaginaDTO<>(mapped, this.page, this.size, this.totalElements);
    }

    public List<T> getData() { return data; }
    public int getPage() { return page; }
    public int getSize() { return size; }
    public long getTotalElements() { return totalElements; }
    public int getTotalPages() { return totalPages; }
}