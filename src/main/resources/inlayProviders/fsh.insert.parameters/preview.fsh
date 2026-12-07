RuleSet: bundleEntry(type, id)
* fullUrl = "http://example.org/fhir/{type}/{id}"
* resource = {id}

Instance: MyBundle
InstanceOf: Bundle
* type = #collection
* entry[+] insert bundleEntry(Patient, example-patient)
