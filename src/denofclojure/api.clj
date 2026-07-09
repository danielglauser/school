(ns denofclojure.api
  (:require [reitit.ring :as ring]
            [reitit.coercion.malli]
            [reitit.openapi :as openapi]
            [reitit.ring.coercion :as coercion]
            [reitit.swagger :as swagger]
            [reitit.swagger-ui :as swagger-ui]
            [reitit.ring.middleware.muuntaja :as muuntaja]
            [reitit.ring.middleware.exception :as exception]
            [reitit.ring.middleware.parameters :as parameters]
            [reitit.dev.pretty :as pretty]
            [ring.adapter.jetty :as jetty]
            [muuntaja.core :as m]
            [malli.util :as mu]
            [denofclojure.course :as course]))

(defn course-catalog-handler [_]
  {:status 200
   :body (course/get-course-catalog)})

(defn current-courses-handler [_]
  {:status 200
   :body (course/get-current-courses)})

(def app
  (ring/ring-handler
    (ring/router
      [["/openapi.json"
        {:get {:no-doc true
               :openapi {:info {:title "school-api"
                                :description "Course catalog API with reitit + malli + OpenAPI 3.1"
                                :version "0.0.1"}}
               :handler (openapi/create-openapi-handler)}}]
       ["/swagger.json"
        {:get {:no-doc true
               :swagger {:info {:title "school-api"
                                :description "Course catalog API with reitit + malli + Swagger 2.0 (for compatibility)"
                                :version "0.0.1"}}
               :handler (swagger/create-swagger-handler)}}]

       ["/courses"
        {:tags #{"courses"}
         :get {:summary "Retrieve the course catalog"
               :description "Returns a generated list of course instances matching the CourseCatalog schema."
               :responses {200 {:description "A collection of course instances"
                                :body course/CourseCatalog}}
               :handler course-catalog-handler}}]
       ["/current-courses"
        {:tags #{"courses"}
         :get {:summary "Retrieve currently offered courses"
               :description "Returns sample data for 10 currently offered course instances."
               :responses {200 {:description "Currently offered course instances"
                                :body course/CourseCatalog}}
               :handler current-courses-handler}}]]

      {:exception pretty/exception
       :data {:coercion (reitit.coercion.malli/create
                          {:error-keys #{:type :coercion :in :schema :value :errors :humanized}
                           :compile mu/closed-schema
                           :strip-extra-keys true
                           :default-values true})
              :muuntaja m/instance
              :middleware [;; swagger & openapi
                           swagger/swagger-feature
                           openapi/openapi-feature
                           ;; query-params & form-params
                           parameters/parameters-middleware
                           ;; content-negotiation
                           muuntaja/format-negotiate-middleware
                           ;; encoding response body
                           muuntaja/format-response-middleware
                           ;; exception handling
                           exception/exception-middleware
                           ;; decoding request body
                           muuntaja/format-request-middleware
                           ;; coercing response bodies
                           coercion/coerce-response-middleware
                           ;; coercing request parameters
                           coercion/coerce-request-middleware]}})

    (ring/routes
      (swagger-ui/create-swagger-ui-handler
        {:path "/"
         :config {:validatorUrl nil
                  :urls [{:name "openapi", :url "openapi.json"}
                         {:name "swagger", :url "swagger.json"}]
                  :urls.primaryName "openapi"
                  :operationsSorter "alpha"}})
      (ring/create-default-handler))))

(defn start-server
  "Start the HTTP server on the given port. Returns the server instance (join? false).
  Serves Swagger UI at / (defaults to OpenAPI), OpenAPI spec at /openapi.json,
  Swagger 2.0 spec at /swagger.json (for compatibility), the catalog at /courses,
  and currently offered courses at /current-courses."
  [port]
  (jetty/run-jetty #'app {:port port :join? false}))

(defn stop-server
  "Stop the given server instance."
  [server]
  (.stop server))