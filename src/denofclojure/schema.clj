(ns denofclojure.schema
  (:require [malli.core :as malli]
            [malli.util :as mu]))

(def registry
  "Domain schema registry. Recursive links use [:ref ...] per Malli README."
  (merge
   (malli/default-schemas)
   (mu/schemas)
   {::Course
    [:map
     [:id :string]
     [:name :string]
     [:content :string]]

    ::CourseInstance
    [:merge
     [:ref ::Course]
     [:map
      [:start-date inst?]
      [:end-date inst?]
      [:current :boolean]
      [:teacher [:ref ::Teacher]]
      [:registered-students [:vector {:gen/max 3} [:ref ::Student]]]]]

    ::CourseCatalog
    [:vector [:ref ::CourseInstance]]

    ::Person
    [:map
     [:id :string]
     [:name :string]
     [:age [:int {:min 0 :max 125}]]]

    ::Student
    [:merge
     [:ref ::Person]
     [:map
      [:registered-courses [:vector {:gen/max 3} [:ref ::CourseInstance]]]]]

    ::Teacher
    [:merge
     [:ref ::Person]
     [:map
      [:teaching [:vector {:gen/max 3} [:ref ::CourseInstance]]]]]}))

(defn schema
  "Resolve a schema keyword from the domain registry."
  [k]
  (malli/schema [:ref k] {:registry registry}))

(def Course
  (schema ::Course))

(def CourseInstance
  (schema ::CourseInstance))

(def CourseCatalog
  (schema ::CourseCatalog))

(def Person
  (schema ::Person))

(def Student
  (schema ::Student))

(def Teacher
  (schema ::Teacher))
