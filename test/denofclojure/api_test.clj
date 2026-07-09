(ns denofclojure.api-test
  (:require [clojure.instant :as instant]
            [clojure.test :refer [deftest is testing]]
            [clojure.test.check.clojure-test :refer [defspec]]
            [clojure.test.check.generators :as gen]
            [clojure.test.check.properties :as prop]
            [denofclojure.api :as api]
            [denofclojure.course :as course]
            [malli.core :as malli]
            [clojure.data.json :as json]))

(defn- parse-course-instance
  "Restore date fields on a course instance and nested related courses for schema validation."
  [instance]
  (cond-> instance
    (:start-date instance) (update :start-date instant/read-instant-date)
    (:end-date instance) (update :end-date instant/read-instant-date)
    (get-in instance [:teacher :teaching])
    (update-in [:teacher :teaching] #(mapv parse-course-instance %))
    (:registered-students instance)
    (update :registered-students
            (fn [students]
              (mapv (fn [student]
                      (cond-> student
                        (:registered-courses student)
                        (update :registered-courses #(mapv parse-course-instance %))))
                    students)))))

(defn- parse-json-catalog
  "Parse JSON catalog body and restore date fields to instants for schema validation."
  [body]
  (mapv parse-course-instance
        (json/read-str (slurp body) :key-fn keyword)))

(deftest test-course-catalog-handler
  (testing "course-catalog-handler returns 200 with (pre-encoded) catalog data"
    (let [resp (api/course-catalog-handler {:request-method :get :uri "/courses"})]
      (is (= 200 (:status resp)))
      ;; The bare handler returns raw data (middleware on the full app does encoding + header)
      (let [body (:body resp)]
        (is (vector? body))
        (is (malli/validate course/CourseCatalog body))))))

(deftest test-current-courses-handler
  (testing "current-courses-handler returns 200 with 10 currently offered courses"
    (let [resp (api/current-courses-handler {:request-method :get :uri "/current-courses"})]
      (is (= 200 (:status resp)))
      (let [body (:body resp)]
        (is (vector? body))
        (is (= course/current-courses-count (count body)))
        (is (malli/validate course/CourseCatalog body))
        (is (every? #(malli/validate course/CourseInstance %) body))
        (is (every? :current body))))))

(deftest test-app-get-courses
  (testing "GET /courses via the ring app returns valid catalog JSON"
    (let [req {:request-method :get :uri "/courses" :headers {"accept" "application/json"}}
          resp (api/app req)]
      (is (= 200 (:status resp)))
      (is (some? (re-find #"^application/json" (get-in resp [:headers "Content-Type"] ""))))
      (let [catalog (parse-json-catalog (:body resp))]
        (is (malli/validate course/CourseCatalog catalog)))))
  (testing "unknown routes return 404 via default handler"
    (let [resp (api/app {:request-method :get :uri "/does-not-exist"})]
      (is (= 404 (:status resp))))))

(deftest test-app-get-current-courses
  (testing "GET /current-courses via the ring app returns 10 current course instances as JSON"
    (let [req {:request-method :get :uri "/current-courses" :headers {"accept" "application/json"}}
          resp (api/app req)]
      (is (= 200 (:status resp)))
      (is (some? (re-find #"^application/json" (get-in resp [:headers "Content-Type"] ""))))
      (let [courses (parse-json-catalog (:body resp))]
        (is (= course/current-courses-count (count courses)))
        (is (malli/validate course/CourseCatalog courses))
        (is (every? :current courses))))))

(deftest test-server-lifecycle
  (testing "start-server and stop-server can be called without error"
    (let [server (api/start-server 0)]
      (is (some? server))
      (is (nil? (api/stop-server server))))))

(deftest test-docs-endpoints
  (testing "GET /swagger.json returns a swagger 2.0 spec including our course routes"
    (let [req {:request-method :get :uri "/swagger.json" :headers {"accept" "application/json"}}
          resp (api/app req)
          doc (json/read-str (slurp (:body resp)) :key-fn keyword)]
      (is (= 200 (:status resp)))
      (is (some? (re-find #"^application/json" (get-in resp [:headers "Content-Type"] ""))))
      (is (= "2.0" (:swagger doc)))
      (is (contains? (:paths doc) (keyword "/courses")))
      (is (contains? (:paths doc) (keyword "/current-courses")))))
  (testing "GET /openapi.json returns an openapi 3 spec including our course routes"
    (let [req {:request-method :get :uri "/openapi.json" :headers {"accept" "application/json"}}
          resp (api/app req)
          doc (json/read-str (slurp (:body resp)) :key-fn keyword)]
      (is (= 200 (:status resp)))
      (is (some? (re-find #"^application/json" (get-in resp [:headers "Content-Type"] ""))))
      (is (contains? doc :openapi))
      (is (contains? (:paths doc) (keyword "/courses")))
      (is (contains? (:paths doc) (keyword "/current-courses"))))))

;; --- Property-based tests (via test.check) ---

(defspec handler-always-returns-200-with-valid-catalog-data 50
  (prop/for-all [_ gen/any]
    (let [resp (api/course-catalog-handler {})]
      (and (= 200 (:status resp))
           (let [body (:body resp)]
             (and (vector? body)
                  (malli/validate course/CourseCatalog body)))))))

(defspec current-courses-handler-always-returns-10-current-courses 50
  (prop/for-all [_ gen/any]
    (let [resp (api/current-courses-handler {})]
      (and (= 200 (:status resp))
           (let [body (:body resp)]
             (and (vector? body)
                  (= course/current-courses-count (count body))
                  (malli/validate course/CourseCatalog body)
                  (every? :current body)))))))

(defspec app-always-serves-valid-catalog-on-get-courses 50
  (prop/for-all [_ gen/any]
    (let [resp (api/app {:request-method :get :uri "/courses" :headers {"accept" "application/json"}})]
      (and (= 200 (:status resp))
           (let [catalog (parse-json-catalog (:body resp))]
             (malli/validate course/CourseCatalog catalog))))))

(defspec app-always-serves-10-current-courses 50
  (prop/for-all [_ gen/any]
    (let [resp (api/app {:request-method :get :uri "/current-courses" :headers {"accept" "application/json"}})]
      (and (= 200 (:status resp))
           (let [courses (parse-json-catalog (:body resp))]
             (and (= course/current-courses-count (count courses))
                  (malli/validate course/CourseCatalog courses)
                  (every? :current courses)))))))

(defspec unknown-routes-always-404 20
  (prop/for-all [path (gen/fmap #(str "/nonexistent-" %) gen/string-alphanumeric)]
    (let [resp (api/app {:request-method :get :uri path})]
      (= 404 (:status resp)))))
