# Methodology

[← Back to README](../README.md)

The development is organised in seven phases with the final delivery around 10 January. The implementation phases follow the order of the features: first the basic ones, then the intermediate ones and finally the advanced ones.

| Phase | Description | Dates |
|:---:|---|---|
| **1** | Definition of features and screens (wireframes, entity model, algorithm, complementary technology, README) | 28 Sep – 4 Oct 2026 |
| **2** | Repository, tests and CI (backend and frontend projects, minimal feature, automated tests, continuous integration and static code analysis) | 5 Oct – 26 Oct 2026 |
| **3** | Version 0.1 - Basic features (MVP) and Docker | 27 Oct – 28 Nov 2026 |
| **4** | Version 0.2 - Intermediate features (search, customisation, recommendations, PDF ticket, inventory, cash register closing) and deployment | 4 Dec – 20 Dec 2026 |
| **5** | Version 1.0 - Advanced features (charts, stock estimation) | 21 Dec – 27 Dec 2026 |
| **6** | Report | 28 Dec 2026 – 10 Jan 2027 |
| **7** | Defence | To be determined |

```mermaid
gantt
    title Final Degree Project schedule (28 Sep 2026 - 10 Jan 2027)
    dateFormat YYYY-MM-DD
    axisFormat %d/%m
    tickInterval 1week

    section Phase 1 - Definition
    Screen wireframes                                :done, f1a, 2026-09-28, 3d
    Entity model and permissions                     :done, f1b, 2026-10-01, 2d
    Algorithm and complementary technology           :done, f1c, 2026-10-03, 2d
    README and phase documentation                   :done, f1d, 2026-09-29, 6d

    section Phase 2 - Repository, tests and CI
    Phase planning and GitHub issues                 :done, f2a, 2026-10-07, 7d
    MySQL database and Spring Boot backend           :done, f2b, 2026-10-13, 1d
    OpenAPI documentation                            :done, f2c, 2026-10-14, 1d
    React frontend                                   :done, f2d, 2026-10-19, 1d
    Backend automated tests                          :done, f2e, 2026-10-21, 1d
    Frontend automated tests                         :done, f2f, 2026-10-21, 1d
    Continuous integration with GitHub Actions       :done, f2g, 2026-10-25, 1d
    Static code analysis with SonarQube Cloud        :done, f2h, 2026-10-25, 5d
    Phase 2 documentation                            :done, f2i, 2026-10-25, 5d

    section Phase 3 - Version 0.1
    Phase planning and GitHub issues                 :done, f3p, 2026-11-01, 2d
    Line endings and domain model                    :done, f3m, 2026-11-02, 1d
    AI context file and domain model documentation   :done, f3n, 2026-11-03, 1d
    DTOs, paginated products API and error handling  :done, f3o, 2026-11-03, 1d
    Sample data and product images                   :done, f3s, 2026-11-04, 1d
    Log in, roles and HTTPS                          :done, f3a, 2026-11-09, 1d
    Client layout, log in, profile and order history :done, f3l, 2026-11-09, 2d
    Docker and continuous delivery                   :done, f3c, 2026-11-09, 2d
    Menu by category                                 :done, f3b, 2026-11-10, 1d
    Product detail and sign up                       :done, f3d, 2026-11-12, 3d
    Cart, checkout and simulated payment             :done, f3k, 2026-11-15, 1d
    Order history, order detail and saved addresses  :done, f3h, 2026-11-16, 1d
    Kombo name in the interface                      :done, f3q, 2026-11-21, 1d
    Profile settings, picture and account deletion   :done, f3u, 2026-11-21, 1d
    Order dashboard and counter orders               :done, f3e, 2026-11-21, 2d
    Documentation of the profile and the dashboard   :done, f3x, 2026-11-22, 1d
    Product, combo and employee management           :done, f3g, 2026-11-22, 1d
    Profile link, long names and searchable lists    :done, f3v, 2026-11-24, 1d
    Order phone, refunds and cancellation            :done, f3w, 2026-11-24, 1d
    Removing products from kombos                    :done, f3y, 2026-11-25, 1d
    Documentation review against the code            :done, f3z, 2026-11-25, 1d
    Phase 3 documentation (version 0.1)              :done, f3r, 2026-11-25, 4d
    Screenshots and video of version 0.1             :done, f3t, 2026-11-25, 4d
    Release workflow and test release 0.0.1          :done, f3i, 2026-11-28, 1d
    Release 0.1.0                                    :done, f3j, 2026-11-28, 1d

    section Phase 4 - Version 0.2
    Open kombos and sizes                            :f4h, 2026-12-04, 4d
    Search, filters and customisation                :f4a, after f4h, 4d
    Recommendation algorithm and PDF ticket          :f4b, after f4a, 3d
    Inventory and cash register closing              :f4c, after f4b, 3d
    Deployment and release 0.2                       :f4d, after f4c, 3d

    section Phase 5 - Version 1.0
    Dashboard, charts and stock estimation           :f5a, 2026-12-21, 4d
    Database migration and release 1.0               :f5b, after f5a, 3d

    section Phase 6 - Report
    Report                                           :f6a, 2026-12-28, 14d
    Final Degree Project delivery                    :milestone, m1, 2027-01-10, 0d
```
