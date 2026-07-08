(ns denofclojure.school
  (:require [denofclojure.course :as course]
            [denofclojure.api :as api])
  (:gen-class))

(defn get-course-catalog
  "Callable entry point to the application."
  []
  (course/get-course-catalog))

(def Course course/Course)

(def CourseCatalog course/CourseCatalog)

(defn -main
  [& args]
  (prn
   (api/start-server 8080)))
