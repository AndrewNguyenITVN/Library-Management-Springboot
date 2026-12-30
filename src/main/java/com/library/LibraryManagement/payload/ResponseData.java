package com.library.LibraryManagement.payload;

import com.fasterxml.jackson.annotation.JsonInclude;
import org.springframework.data.domain.Page;

public class ResponseData {
    private int status = 200;
    private Boolean isSuccess = true;
    private String desc;
    private Object data;
    /** Only present in paged responses. */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private Pagination pagination;

    public Boolean getSuccess() {
        return isSuccess;
    }

    public void setSuccess(Boolean success) {
        isSuccess = success;
    }

    public int getStatus() {
        return status;
    }

    public void setStatus(int status) {
        this.status = status;
    }

    public String getDesc() {
        return desc;
    }

    public void setDesc(String desc) {
        this.desc = desc;
    }

    public Object getData() {
        return data;
    }

    public void setData(Object data) {
        this.data = data;
    }

    public Pagination getPagination() {
        return pagination;
    }

    /** Sets data to the items of this page and fills in the pagination details. */
    public void setPage(Page<?> page) {
        this.data = page.getContent();
        this.pagination = Pagination.of(page);
    }
}
